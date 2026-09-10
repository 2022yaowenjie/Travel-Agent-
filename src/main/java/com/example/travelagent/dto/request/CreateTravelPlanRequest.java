package com.example.travelagent.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

public record CreateTravelPlanRequest(
        @NotBlank @Size(max = 64) String sessionId,
        @NotBlank @Size(max = 2000) String message,
        @Size(max = 100) String origin,
        @Size(max = 100) String destination,
        LocalDate startDate,
        LocalDate endDate,
        @Positive BigDecimal budget,
        @Positive Integer travelers,
        List<@Size(max = 50) String> interests,
        @Size(max = 20) String pace,
        List<@Size(max = 100) String> restrictions
) {
}
