package com.example.travelagent.ai;

import com.example.travelagent.domain.model.EvaluationResult;
import com.example.travelagent.domain.model.PlanDraft;
import com.example.travelagent.domain.model.PlanItemDraft;
import com.example.travelagent.domain.model.TravelConstraints;
import com.example.travelagent.domain.enums.CostCategory;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Component
public class RuleBasedTravelPlanEvaluator implements TravelPlanEvaluator {

    @Override
    public EvaluationResult evaluate(TravelConstraints constraints, PlanDraft draft) {
        List<String> reasons = new ArrayList<>();
        BigDecimal total = draft.items().stream()
                .filter(item -> item.costCategory() != CostCategory.EXCLUDED)
                .map(PlanItemDraft::estimatedCost)
                .filter(cost -> cost != null)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        if (constraints.startDate() != null && constraints.endDate() != null
                && constraints.endDate().isBefore(constraints.startDate())) {
            reasons.add("结束日期不能早于开始日期");
        }
        if (constraints.days() > 0 && constraints.budget() != null) {
            if (total.compareTo(constraints.budget()) > 0) {
                reasons.add("往返交通和住宿核心预算 " + total + " 元超过预算 " + constraints.budget() + " 元");
            }
        }
        if (draft.items().stream().anyMatch(item -> item.dayNumber() < 1 || item.dayNumber() > constraints.days())) {
            reasons.add("存在超出旅行日期范围的行程项");
        }

        Map<Integer, List<PlanItemDraft>> byDay = draft.items().stream()
                .collect(Collectors.groupingBy(PlanItemDraft::dayNumber));
        byDay.forEach((day, items) -> {
            List<PlanItemDraft> sorted = items.stream()
                    .filter(item -> item.startTime() != null && item.endTime() != null)
                    .sorted(Comparator.comparing(PlanItemDraft::startTime))
                    .toList();
            for (int i = 1; i < sorted.size(); i++) {
                if (sorted.get(i).startTime().isBefore(sorted.get(i - 1).endTime())) {
                    reasons.add("第 " + day + " 天的“" + sorted.get(i - 1).title()
                            + "”与“" + sorted.get(i).title() + "”时间冲突");
                }
            }
        });
        return new EvaluationResult(reasons.isEmpty(), List.copyOf(reasons), total);
    }
}
