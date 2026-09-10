package com.example.travelagent.service;

import com.example.travelagent.dto.request.AdjustTravelPlanRequest;
import com.example.travelagent.dto.request.CreateTravelPlanRequest;
import com.example.travelagent.dto.response.TravelPlanResponse;

public interface TravelPlanService {
    TravelPlanResponse create(CreateTravelPlanRequest request);
    TravelPlanResponse adjust(Long planId, AdjustTravelPlanRequest request);
    TravelPlanResponse getById(Long planId);
}
