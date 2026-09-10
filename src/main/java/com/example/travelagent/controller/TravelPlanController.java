package com.example.travelagent.controller;

import com.example.travelagent.dto.request.AdjustTravelPlanRequest;
import com.example.travelagent.dto.request.CreateTravelPlanRequest;
import com.example.travelagent.dto.response.TravelPlanResponse;
import com.example.travelagent.service.TravelPlanService;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/travel-plans")
public class TravelPlanController {

    private final TravelPlanService travelPlanService;

    public TravelPlanController(TravelPlanService travelPlanService) {
        this.travelPlanService = travelPlanService;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public TravelPlanResponse create(@Valid @RequestBody CreateTravelPlanRequest request) {
        return travelPlanService.create(request);
    }

    @PostMapping("/{planId}/adjustments")
    public TravelPlanResponse adjust(@PathVariable Long planId,
                                     @Valid @RequestBody AdjustTravelPlanRequest request) {
        return travelPlanService.adjust(planId, request);
    }

    @GetMapping("/{planId}")
    public TravelPlanResponse getById(@PathVariable Long planId) {
        return travelPlanService.getById(planId);
    }
}
