package com.example.travelagent.ai;

import com.example.travelagent.domain.model.PlanDraft;
import com.example.travelagent.domain.model.TravelConstraints;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class RuleBasedTravelPlannerAgentTest {

    private final RuleBasedTravelPlannerAgent agent = new RuleBasedTravelPlannerAgent();

    @Test
    void generatesItemsForEveryDayWithinBudget() {
        TravelConstraints constraints = constraints(new BigDecimal("5000"));

        PlanDraft draft = agent.generate(constraints);

        assertThat(draft.items()).extracting(item -> item.dayNumber()).contains(1, 2, 3);
        assertThat(draft.items().stream().map(item -> item.estimatedCost())
                .reduce(BigDecimal.ZERO, BigDecimal::add)).isLessThan(constraints.budget());
    }

    @Test
    void onlyMarksExplicitDayAsAffectedWhenRelaxingPlan() {
        TravelConstraints constraints = constraints(new BigDecimal("5000"));
        PlanDraft initial = agent.generate(constraints);
        long originalDayTwoCount = initial.items().stream().filter(item -> item.dayNumber() == 2).count();

        PlanDraft revised = agent.revise(constraints, initial, "第二天太赶了，轻松一点");

        assertThat(revised.affectedDays()).containsExactly(2);
        assertThat(revised.items().stream().filter(item -> item.dayNumber() == 2).count())
                .isLessThan(originalDayTwoCount);
        assertThat(revised.items().stream().filter(item -> item.dayNumber() == 1).toList())
                .containsExactlyElementsOf(initial.items().stream().filter(item -> item.dayNumber() == 1).toList());
    }

    private TravelConstraints constraints(BigDecimal budget) {
        return new TravelConstraints("上海", "杭州", LocalDate.of(2026, 10, 1),
                LocalDate.of(2026, 10, 3), budget, 2, List.of("美食", "自然"),
                "MODERATE", List.of());
    }
}
