package com.example.travelagent.dto.response;

import java.math.BigDecimal;
import java.time.LocalTime;

public record PlanItemResponse(
        Long id,
        int dayNumber,
        LocalTime startTime,
        LocalTime endTime,
        String title,
        String location,
        String description,
        BigDecimal estimatedCost,
        String costCategory,
        int sortOrder
) {
}
