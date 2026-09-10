package com.example.travelagent.domain.model;

import com.example.travelagent.domain.enums.CostCategory;

import java.math.BigDecimal;
import java.time.LocalTime;

public record PlanItemDraft(
        int dayNumber,
        LocalTime startTime,
        LocalTime endTime,
        String title,
        String location,
        String description,
        BigDecimal estimatedCost,
        CostCategory costCategory,
        int sortOrder
) {
    public PlanItemDraft {
        costCategory = costCategory == null ? CostCategory.EXCLUDED : costCategory;
        if (costCategory == CostCategory.EXCLUDED) {
            estimatedCost = BigDecimal.ZERO;
        }
    }
}
