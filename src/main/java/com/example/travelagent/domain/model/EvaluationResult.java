package com.example.travelagent.domain.model;

import java.math.BigDecimal;
import java.util.List;

public record EvaluationResult(boolean valid, List<String> reasons, BigDecimal totalCost) {
}
