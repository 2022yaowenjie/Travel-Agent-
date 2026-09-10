package com.example.travelagent.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record AdjustTravelPlanRequest(@NotBlank @Size(max = 2000) String message) {
}
