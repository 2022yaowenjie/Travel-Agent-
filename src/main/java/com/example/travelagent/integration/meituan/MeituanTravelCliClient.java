package com.example.travelagent.integration.meituan;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Component
public class MeituanTravelCliClient {

    private static final Pattern EXACT_PRICE = Pattern.compile(
            "(?:[￥¥]|人民币|CNY)\\s*(\\d+(?:\\.\\d{1,2})?)(?![\\dXx])"
                    + "|(\\d+(?:\\.\\d{1,2})?)\\s*元",
            Pattern.CASE_INSENSITIVE);

    private final MeituanTravelProperties properties;
    private final MeituanTravelCliRunner runner;
    private final ObjectMapper objectMapper;

    public MeituanTravelCliClient(MeituanTravelProperties properties,
                                  MeituanTravelCliRunner runner,
                                  ObjectMapper objectMapper) {
        this.properties = properties;
        this.runner = runner;
        this.objectMapper = objectMapper;
    }

    public MeituanTravelQueryResult query(String city, String query, String originalQuery) {
        if (!properties.enabled()) {
            return MeituanTravelQueryResult.unavailable(query,
                    "美团旅行 Skill 未启用，请设置 travel.meituan.enabled=true。");
        }
        if (!properties.configured()) {
            return MeituanTravelQueryResult.unavailable(query,
                    "尚未配置美团旅行 Token，请在 application-local.yml 的 travel.meituan.token 中填写。");
        }

        List<String> command = command(city, query, originalQuery);
        Map<String, String> environment = new LinkedHashMap<>();
        environment.put("MEITUAN_HT_TOKEN", properties.token());
        environment.put("MEITUAN_RAW_JSON", "1");

        MeituanCliExecution execution = runner.run(command, environment,
                properties.timeout(), properties.maxOutputCharacters());
        if (execution.timedOut()) {
            return MeituanTravelQueryResult.unavailable(query,
                    "美团旅行查询超过 " + properties.timeout().toSeconds() + " 秒，已终止本次查询。");
        }
        if (execution.exitCode() != 0) {
            String detail = safeDetail(execution.errorOutput().isBlank()
                    ? execution.standardOutput() : execution.errorOutput());
            return MeituanTravelQueryResult.unavailable(query,
                    "美团旅行查询失败（退出码 " + execution.exitCode() + "）：" + detail);
        }

        String content = extractContent(execution.standardOutput());
        if (content.isBlank()) {
            return MeituanTravelQueryResult.unavailable(query, "美团旅行查询没有返回内容。");
        }
        String notice = "结果来自美团酒旅 Skill；链接、库存和价格以最终预订页面为准。"
                + (execution.outputTruncated() ? "返回内容过长，已按本地配置截断。" : "");
        return new MeituanTravelQueryResult(true, query, content,
                containsExactNumericPrice(content), notice);
    }

    private List<String> command(String city, String query, String originalQuery) {
        List<String> command = new ArrayList<>();
        command.add(isWindows() ? "npx.cmd" : "npx");
        command.add("--yes");
        command.add(properties.cliPackage());
        command.add("query");
        command.add("--query");
        command.add(query);
        command.add("--origin-query");
        command.add(originalQuery == null || originalQuery.isBlank() ? query : originalQuery);
        command.add("--channel");
        command.add(properties.channel());
        if (city != null && !city.isBlank()) {
            command.add("--city");
            command.add(city.trim());
        }
        return List.copyOf(command);
    }

    private String extractContent(String output) {
        if (output == null || output.isBlank()) return "";
        String trimmed = output.trim();
        try {
            JsonNode root = objectMapper.readTree(trimmed);
            if (root.path("status").asText().equals("success")) {
                JsonNode data = root.path("data");
                if (data.isTextual()) return data.asText().trim();
                if (!data.isMissingNode() && !data.isNull()) {
                    return objectMapper.writeValueAsString(data);
                }
            }
        } catch (Exception ignored) {
            // 兼容 CLI 未来直接输出 Markdown 的情况。
        }
        return trimmed;
    }

    private boolean containsExactNumericPrice(String content) {
        Matcher matcher = EXACT_PRICE.matcher(content);
        while (matcher.find()) {
            String amount = matcher.group(1) == null ? matcher.group(2) : matcher.group(1);
            try {
                if (new BigDecimal(amount).signum() >= 0) return true;
            } catch (NumberFormatException ignored) {
                // 继续查找下一个明确价格。
            }
        }
        return false;
    }

    private String safeDetail(String value) {
        String detail = value == null || value.isBlank() ? "未知错误" : value;
        if (properties.token() != null && !properties.token().isBlank()) {
            detail = detail.replace(properties.token(), "***");
        }
        detail = detail.replaceAll("(?i)(authorization|token)\\s*[:=]\\s*\\S+", "$1=***")
                .replaceAll("\\s+", " ").trim();
        return detail.length() > 500 ? detail.substring(0, 500) + "…" : detail;
    }

    private boolean isWindows() {
        return System.getProperty("os.name", "").toLowerCase(Locale.ROOT).contains("win");
    }
}
