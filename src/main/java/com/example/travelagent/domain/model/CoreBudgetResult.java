package com.example.travelagent.domain.model;

import java.math.BigDecimal;
import java.util.List;

public record CoreBudgetResult(
        BigDecimal outboundTransport,
        BigDecimal returnTransport,
        BigDecimal accommodation,
        BigDecimal total,
        String currency,
        List<String> excludedCosts
) {
    public CoreBudgetResult {
        excludedCosts = excludedCosts == null ? List.of() : List.copyOf(excludedCosts);
    }
}
