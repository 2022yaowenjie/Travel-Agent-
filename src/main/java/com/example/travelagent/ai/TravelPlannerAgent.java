package com.example.travelagent.ai;

import com.example.travelagent.domain.model.PlanDraft;
import com.example.travelagent.domain.model.TravelConstraints;

import java.util.List;

public interface TravelPlannerAgent {
    PlanDraft generate(TravelConstraints constraints);
    PlanDraft revise(TravelConstraints constraints, PlanDraft currentPlan, String instruction);
    PlanDraft refine(TravelConstraints constraints, PlanDraft draft, List<String> evaluationReasons);
}
