package com.example.travelagent.integration.amap;

import com.fasterxml.jackson.databind.JsonNode;

public final class AmapResponseSupport {

    private AmapResponseSupport() {
    }

    public static void requireSuccess(JsonNode response, String operation) {
        if (response == null || !"1".equals(response.path("status").asText())) {
            String info = response == null ? "空响应" : response.path("info").asText("未知错误");
            throw new IllegalStateException(operation + "失败：" + info);
        }
    }

    public static long longValue(JsonNode node, String field) {
        String value = node.path(field).asText();
        if (value == null || value.isBlank()) return 0L;
        try {
            return Math.round(Double.parseDouble(value));
        } catch (NumberFormatException ex) {
            return 0L;
        }
    }

    public static String flexibleText(JsonNode node) {
        if (node == null || node.isMissingNode() || node.isNull()) return "";
        if (node.isTextual() || node.isNumber()) return node.asText();
        if (node.isArray() && !node.isEmpty()) return node.get(0).asText("");
        return "";
    }
}
