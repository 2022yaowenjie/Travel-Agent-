package com.example.travelagent.integration.meituan;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

class MeituanTravelCliClientTest {

    @Test
    void invokesOfficialCliWithoutPuttingTokenInCommandAndReadsWrappedContent() {
        CapturingRunner runner = new CapturingRunner(new MeituanCliExecution(
                0, false,
                "{\"status\":\"success\",\"data\":\"杭州酒店A ￥388元/晚\"}",
                "", false));
        MeituanTravelCliClient client = client("test-secret-token", runner);

        MeituanTravelQueryResult result = client.query(
                "杭州", "查询杭州酒店", "我想查询杭州酒店");

        assertThat(result.available()).isTrue();
        assertThat(result.content()).isEqualTo("杭州酒店A ￥388元/晚");
        assertThat(result.containsExactNumericPrice()).isTrue();
        assertThat(runner.command).contains("@meituan-travel/ht-ai@0.0.6",
                "query", "--origin-query", "我想查询杭州酒店",
                "--channel", "meituan-developer", "--city", "杭州");
        assertThat(runner.command).doesNotContain("test-secret-token");
        assertThat(runner.environment)
                .containsEntry("MEITUAN_HT_TOKEN", "test-secret-token")
                .containsEntry("MEITUAN_RAW_JSON", "1");
    }

    @Test
    void doesNotTreatMaskedPriceAsAnExactBudgetNumber() {
        CapturingRunner runner = new CapturingRunner(new MeituanCliExecution(
                0, false,
                "{\"status\":\"success\",\"data\":\"杭州酒店A ￥4XX起/晚\"}",
                "", false));

        MeituanTravelQueryResult result = client("token", runner)
                .query("杭州", "查询杭州酒店", "查询杭州酒店");

        assertThat(result.available()).isTrue();
        assertThat(result.containsExactNumericPrice()).isFalse();
    }

    @Test
    void returnsUnavailableWithoutStartingCliWhenTokenIsMissing() {
        CapturingRunner runner = new CapturingRunner(new MeituanCliExecution(
                0, false, "unexpected", "", false));

        MeituanTravelQueryResult result = client("", runner)
                .query("杭州", "推荐杭州景点", "推荐杭州景点");

        assertThat(result.available()).isFalse();
        assertThat(result.notice()).contains("application-local.yml");
        assertThat(runner.called).isFalse();
    }

    @Test
    void redactsTokenFromCliError() {
        CapturingRunner runner = new CapturingRunner(new MeituanCliExecution(
                3, false, "", "Token: test-secret-token 鉴权失败", false));

        MeituanTravelQueryResult result = client("test-secret-token", runner)
                .query("杭州", "推荐杭州景点", "推荐杭州景点");

        assertThat(result.available()).isFalse();
        assertThat(result.notice()).contains("退出码 3").doesNotContain("test-secret-token");
    }

    @Test
    void reportsTimeoutWithoutInventingResult() {
        CapturingRunner runner = new CapturingRunner(new MeituanCliExecution(
                -1, true, "", "", false));

        MeituanTravelQueryResult result = client("token", runner)
                .query("杭州", "推荐杭州景点", "推荐杭州景点");

        assertThat(result.available()).isFalse();
        assertThat(result.notice()).contains("150 秒");
    }

    private MeituanTravelCliClient client(String token, CapturingRunner runner) {
        MeituanTravelProperties properties = new MeituanTravelProperties(
                true, token, "@meituan-travel/ht-ai@0.0.6", "meituan-developer",
                Duration.ofSeconds(150), 60_000);
        return new MeituanTravelCliClient(properties, runner, new ObjectMapper());
    }

    private static class CapturingRunner implements MeituanTravelCliRunner {
        private final MeituanCliExecution result;
        private boolean called;
        private List<String> command = List.of();
        private Map<String, String> environment = Map.of();

        private CapturingRunner(MeituanCliExecution result) {
            this.result = result;
        }

        @Override
        public MeituanCliExecution run(List<String> command, Map<String, String> environment,
                                       Duration timeout, int maxOutputCharacters) {
            this.called = true;
            this.command = List.copyOf(command);
            this.environment = Map.copyOf(environment);
            return result;
        }
    }
}
