package com.example.travelagent.integration.meituan;

record MeituanCliExecution(
        int exitCode,
        boolean timedOut,
        String standardOutput,
        String errorOutput,
        boolean outputTruncated
) {
}
