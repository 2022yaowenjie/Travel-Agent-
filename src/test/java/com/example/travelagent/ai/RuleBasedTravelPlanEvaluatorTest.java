package com.example.travelagent.ai;

import com.example.travelagent.domain.model.EvaluationResult;
import com.example.travelagent.domain.model.PlanDraft;
import com.example.travelagent.domain.model.PlanItemDraft;
import com.example.travelagent.domain.model.TravelConstraints;
import com.example.travelagent.domain.enums.CostCategory;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;

class RuleBasedTravelPlanEvaluatorTest {

    private final RuleBasedTravelPlanEvaluator evaluator = new RuleBasedTravelPlanEvaluator();

    @Test
    void onlyCountsRoundTripTransportAndAccommodationAgainstBudget() {
        TravelConstraints constraints = new TravelConstraints("上海", "杭州",
                LocalDate.of(2026, 10, 1), LocalDate.of(2026, 10, 3),
                new BigDecimal("500"), 2, List.of(), "MODERATE", List.of());
        List<PlanItemDraft> items = List.of(
                item("09:00", "10:00", "景点门票", "1000", CostCategory.EXCLUDED, 1),
                item("19:00", "23:00", "住宿", "600", CostCategory.ACCOMMODATION, 2));

        EvaluationResult result = evaluator.evaluate(constraints, new PlanDraft("", items, Set.of()));

        assertThat(result.valid()).isFalse();
        assertThat(result.totalCost()).isEqualByComparingTo("600");
        assertThat(result.reasons()).anyMatch(reason -> reason.contains("核心预算"));
    }

    @Test
    void detectsOverlappingActivities() {
        TravelConstraints constraints = new TravelConstraints("上海", "杭州",
                LocalDate.of(2026, 10, 1), LocalDate.of(2026, 10, 1),
                new BigDecimal("2000"), 1, List.of(), "MODERATE", List.of());
        List<PlanItemDraft> items = List.of(
                item("09:00", "11:00", "活动一", "100", CostCategory.EXCLUDED, 1),
                item("10:30", "12:00", "活动二", "100", CostCategory.EXCLUDED, 2));

        EvaluationResult result = evaluator.evaluate(constraints, new PlanDraft("", items, Set.of(1)));

        assertThat(result.valid()).isFalse();
        assertThat(result.reasons()).anyMatch(reason -> reason.contains("时间冲突"));
    }

    private PlanItemDraft item(String start, String end, String title, String cost,
                               CostCategory category, int order) {
        return new PlanItemDraft(1, LocalTime.parse(start), LocalTime.parse(end), title,
                "杭州", "", new BigDecimal(cost), category, order);
    }
}
