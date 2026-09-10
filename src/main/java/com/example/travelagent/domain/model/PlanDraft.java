package com.example.travelagent.domain.model;

import java.util.List;
import java.util.Set;

public record PlanDraft(String summary, List<PlanItemDraft> items, Set<Integer> affectedDays) {
    public PlanDraft {
        items = items == null ? List.of() : List.copyOf(items);
        affectedDays = affectedDays == null ? Set.of() : Set.copyOf(affectedDays);
    }
}
