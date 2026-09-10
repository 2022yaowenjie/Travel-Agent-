package com.example.travelagent.domain.model;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;

public record TravelConstraints(
        String origin,
        String destination,
        LocalDate startDate,
        LocalDate endDate,
        BigDecimal budget,
        Integer travelers,
        List<String> interests,
        String pace,
        List<String> restrictions
) {
    public TravelConstraints {
        interests = interests == null ? List.of() : List.copyOf(interests);
        restrictions = restrictions == null ? List.of() : List.copyOf(restrictions);
        travelers = travelers == null ? 1 : travelers;
        pace = pace == null || pace.isBlank() ? "MODERATE" : pace.toUpperCase();
    }

    public int days() {
        if (startDate == null || endDate == null || endDate.isBefore(startDate)) {
            return 0;
        }
        return Math.toIntExact(ChronoUnit.DAYS.between(startDate, endDate)) + 1;
    }

    public List<String> missingFields() {
        List<String> missing = new ArrayList<>();
        if (origin == null || origin.isBlank()) missing.add("origin");
        if (destination == null || destination.isBlank()) missing.add("destination");
        if (startDate == null) missing.add("startDate");
        if (endDate == null) missing.add("endDate");
        if (budget == null) missing.add("budget");
        return missing;
    }
}
