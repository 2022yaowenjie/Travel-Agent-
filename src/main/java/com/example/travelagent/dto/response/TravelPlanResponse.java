package com.example.travelagent.dto.response;

import com.example.travelagent.domain.model.TravelConstraints;
import com.example.travelagent.integration.railway.RoundTripTransportResult;

import java.math.BigDecimal;
import java.util.List;

public record TravelPlanResponse(
        Long planId,
        String sessionId,
        String status,
        int version,
        TravelConstraints constraints,
        String summary,
        BigDecimal totalEstimatedCost,
        List<String> questions,
        List<String> reasons,
        RoundTripTransportResult transportDetails,
        List<PlanItemResponse> items
) {
}
