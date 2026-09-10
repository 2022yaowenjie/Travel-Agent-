package com.example.travelagent.ai;

import com.example.travelagent.domain.model.EvaluationResult;
import com.example.travelagent.domain.model.PlanDraft;
import com.example.travelagent.domain.model.TravelConstraints;

public interface TravelPlanEvaluator {
    EvaluationResult evaluate(TravelConstraints constraints, PlanDraft draft);
}
