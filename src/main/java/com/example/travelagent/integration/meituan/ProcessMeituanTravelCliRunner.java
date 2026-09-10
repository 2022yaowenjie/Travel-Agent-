package com.example.travelagent.integration.meituan;

import org.springframework.stereotype.Component;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

@Component
class ProcessMeituanTravelCliRunner implements MeituanTravelCliRunner {

    @Override
    public MeituanCliExecution run(List<String> command, Map<String, String> environment,
                                   Duration timeout, int maxOutputCharacters) {
        Process process;
        try {
            ProcessBuilder builder = new ProcessBuilder(command);
            builder.environment().putAll(environment);
            process = builder.start();
        } catch (IOException ex) {
            return new MeituanCliExecution(-1, false, "", ex.getMessage(), false);
        }

        try (ExecutorService executor = Executors.newVirtualThreadPerTaskExecutor()) {
            Future<CapturedOutput> stdout = executor.submit(
                    () -> read(process.getInputStream(), maxOutputCharacters));
            Future<CapturedOutput> stderr = executor.submit(
                    () -> read(process.getErrorStream(), maxOutputCharacters));

            boolean completed = process.waitFor(timeout.toMillis(), TimeUnit.MILLISECONDS);
            if (!completed) {
                process.descendants().forEach(ProcessHandle::destroyForcibly);
                process.destroyForcibly();
                process.waitFor(5, TimeUnit.SECONDS);
            }

            CapturedOutput standardOutput = getOutput(stdout);
            CapturedOutput errorOutput = getOutput(stderr);
            int exitCode = completed ? process.exitValue() : -1;
            return new MeituanCliExecution(exitCode, !completed,
                    standardOutput.text(), errorOutput.text(),
                    standardOutput.truncated() || errorOutput.truncated());
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
            process.descendants().forEach(ProcessHandle::destroyForcibly);
            process.destroyForcibly();
            return new MeituanCliExecution(-1, true, "", "调用被中断", false);
        }
    }

    private CapturedOutput read(InputStream input, int limit) throws IOException {
        char[] buffer = new char[4096];
        StringBuilder result = new StringBuilder(Math.min(limit, 8192));
        boolean truncated = false;
        int count;
        try (Reader reader = new InputStreamReader(input, StandardCharsets.UTF_8)) {
            while ((count = reader.read(buffer)) != -1) {
                int remaining = limit - result.length();
                if (remaining > 0) result.append(buffer, 0, Math.min(remaining, count));
                if (count > remaining) truncated = true;
            }
        }
        return new CapturedOutput(result.toString(), truncated);
    }

    private CapturedOutput getOutput(Future<CapturedOutput> output) {
        try {
            return output.get(5, TimeUnit.SECONDS);
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
            return new CapturedOutput("", true);
        } catch (ExecutionException | java.util.concurrent.TimeoutException ex) {
            return new CapturedOutput("", true);
        }
    }

    private record CapturedOutput(String text, boolean truncated) {
    }
}
