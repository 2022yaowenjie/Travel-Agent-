package com.example.travelagent.ai;

import com.example.travelagent.domain.model.PlanDraft;
import com.example.travelagent.domain.model.PlanItemDraft;
import com.example.travelagent.domain.model.TravelConstraints;
import com.example.travelagent.domain.enums.CostCategory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Component
@ConditionalOnProperty(prefix = "travel.ai", name = "enabled", havingValue = "false", matchIfMissing = true)
public class RuleBasedTravelPlannerAgent implements TravelPlannerAgent {

    private static final Pattern DAY_PATTERN = Pattern.compile("第([一二三四五六七八九十\\d]+)天");

    @Override
    public PlanDraft generate(TravelConstraints constraints) {
        List<PlanItemDraft> items = new ArrayList<>();
        BigDecimal dailyBudget = constraints.budget()
                .divide(BigDecimal.valueOf(constraints.days()), 2, RoundingMode.DOWN);
        String interest = constraints.interests().isEmpty() ? "城市特色" : constraints.interests().getFirst();

        for (int day = 1; day <= constraints.days(); day++) {
            int order = 1;
            items.add(item(day, "09:00", "10:30", day == 1 ? "去程交通" : "当地早餐与街区漫步",
                    constraints.destination() + "市区", day == 1
                            ? "往返交通与住宿以外的费用不计入预算；当前票价为规则模式估算，需使用美团旅行 Skill 确认"
                            : "餐饮费用不计入本项目预算",
                    portion(dailyBudget, "0.10"), order++));
            items.add(item(day, "11:00", "13:00", interest + "主题体验",
                    constraints.destination(), "根据实时营业信息选择评分较高且顺路的地点", portion(dailyBudget, "0.18"), order++));
            items.add(item(day, "13:00", "14:30", "当地午餐",
                    constraints.destination(), "优先选择当地特色餐饮，并保留排队时间", portion(dailyBudget, "0.15"), order++));
            if (!"RELAXED".equals(constraints.pace())) {
                items.add(item(day, "15:00", "17:30", day == constraints.days() ? "自由活动与返程准备" : "城市地标游览",
                        constraints.destination(), "同一区域内步行或短途公共交通可达", portion(dailyBudget, "0.16"), order++));
            }
            if (day < constraints.days()) {
                items.add(item(day, "19:00", "23:00", "住宿",
                        constraints.destination() + "舒适型酒店", "入住交通便利区域，具体价格需查询美团确认",
                        portion(dailyBudget, "0.28"), order));
            } else {
                items.add(item(day, "18:00", "21:00", "返程交通",
                        constraints.origin(), "当前票价为规则模式估算，需使用美团旅行 Skill 确认",
                        portion(dailyBudget, "0.10"), order));
            }
        }
        return new PlanDraft("从" + constraints.origin() + "到" + constraints.destination()
                + "的 " + constraints.days() + " 天" + paceText(constraints.pace()) + "行程",
                List.copyOf(items), allDays(constraints.days()));
    }

    @Override
    public PlanDraft revise(TravelConstraints constraints, PlanDraft currentPlan, String instruction) {
        Integer explicitDay = extractDay(instruction);
        Set<Integer> targets = explicitDay == null ? inferAffectedDays(currentPlan, instruction) : Set.of(explicitDay);
        List<PlanItemDraft> revised = new ArrayList<>(currentPlan.items());

        for (Integer day : targets) {
            List<PlanItemDraft> originalDay = revised.stream()
                    .filter(item -> item.dayNumber() == day)
                    .sorted(Comparator.comparingInt(PlanItemDraft::sortOrder))
                    .toList();
            List<PlanItemDraft> newDay = new ArrayList<>(originalDay);

            if (containsAny(instruction, "太赶", "轻松", "放松")) {
                newDay = makeRelaxed(originalDay);
            }
            if (containsAny(instruction, "不想去博物馆", "不要博物馆", "不去博物馆")) {
                newDay = replaceMuseums(newDay);
            }
            if (containsAny(instruction, "迪士尼", "Disney")) {
                BigDecimal cost = dailyBudget(constraints).multiply(new BigDecimal("0.70"));
                newDay = List.of(item(day, "09:00", "20:00", "迪士尼全天游览", "迪士尼度假区",
                        "提前预约门票，并根据当日排队时间动态调整项目顺序", cost, 1));
            }
            if (containsAny(instruction, "酒店太贵", "便宜的酒店", "降低住宿")) {
                newDay = cheaperHotel(newDay);
            }

            revised.removeIf(item -> item.dayNumber() == day);
            revised.addAll(newDay);
        }
        revised.sort(Comparator.comparingInt(PlanItemDraft::dayNumber).thenComparingInt(PlanItemDraft::sortOrder));
        return new PlanDraft("已根据“" + instruction + "”局部调整行程", revised, targets);
    }

    @Override
    public PlanDraft refine(TravelConstraints constraints, PlanDraft draft, List<String> evaluationReasons) {
        BigDecimal total = draft.items().stream()
                .filter(item -> item.costCategory() != CostCategory.EXCLUDED)
                .map(PlanItemDraft::estimatedCost)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        if (total.signum() == 0 || constraints.budget() == null || total.compareTo(constraints.budget()) <= 0) {
            return draft;
        }
        BigDecimal ratio = constraints.budget().multiply(new BigDecimal("0.95"))
                .divide(total, 6, RoundingMode.DOWN);
        List<PlanItemDraft> scaled = draft.items().stream()
                .map(item -> new PlanItemDraft(item.dayNumber(), item.startTime(), item.endTime(), item.title(),
                        item.location(), item.description() + "（已按预算优化）",
                        item.estimatedCost().multiply(ratio).setScale(2, RoundingMode.DOWN),
                        item.costCategory(), item.sortOrder()))
                .toList();
        return new PlanDraft(draft.summary() + "（预算优化版）", scaled, draft.affectedDays());
    }

    private List<PlanItemDraft> makeRelaxed(List<PlanItemDraft> original) {
        List<PlanItemDraft> result = new ArrayList<>(original);
        for (int i = result.size() - 1; i >= 0; i--) {
            if (!"住宿".equals(result.get(i).title())) {
                result.remove(i);
                break;
            }
        }
        return result.stream()
                .map(item -> new PlanItemDraft(item.dayNumber(), item.startTime(), item.endTime(), item.title(),
                        item.location(), item.description() + "；已增加休息和机动时间",
                        item.estimatedCost(), item.costCategory(), item.sortOrder()))
                .toList();
    }

    private List<PlanItemDraft> replaceMuseums(List<PlanItemDraft> items) {
        return items.stream().map(item -> {
            if ((item.title() + item.description()).contains("博物馆")) {
                return new PlanItemDraft(item.dayNumber(), item.startTime(), item.endTime(), "当地街区探索",
                        item.location(), "以市集、街区和城市生活体验替代博物馆", BigDecimal.ZERO,
                        CostCategory.EXCLUDED, item.sortOrder());
            }
            return item;
        }).toList();
    }

    private List<PlanItemDraft> cheaperHotel(List<PlanItemDraft> items) {
        return items.stream().map(item -> {
            if ("住宿".equals(item.title())) {
                return new PlanItemDraft(item.dayNumber(), item.startTime(), item.endTime(), item.title(),
                        item.location().replace("舒适型", "经济型"), "改选公共交通沿线的高评分经济型住宿",
                        item.estimatedCost().multiply(new BigDecimal("0.65")).setScale(2, RoundingMode.DOWN),
                        item.costCategory(), item.sortOrder());
            }
            return item;
        }).toList();
    }

    private Set<Integer> inferAffectedDays(PlanDraft plan, String instruction) {
        Set<Integer> result = new LinkedHashSet<>();
        if (containsAny(instruction, "酒店", "住宿")) {
            plan.items().stream().map(PlanItemDraft::dayNumber).forEach(result::add);
        } else if (containsAny(instruction, "博物馆")) {
            plan.items().stream().filter(item -> (item.title() + item.description()).contains("博物馆"))
                    .map(PlanItemDraft::dayNumber).forEach(result::add);
        } else if (containsAny(instruction, "迪士尼")) {
            result.add(1);
        } else {
            plan.items().stream().map(PlanItemDraft::dayNumber).forEach(result::add);
        }
        return result;
    }

    private Integer extractDay(String instruction) {
        Matcher matcher = DAY_PATTERN.matcher(instruction);
        if (!matcher.find()) return null;
        String value = matcher.group(1);
        if (value.chars().allMatch(Character::isDigit)) return Integer.parseInt(value);
        return switch (value) {
            case "一" -> 1; case "二" -> 2; case "三" -> 3; case "四" -> 4; case "五" -> 5;
            case "六" -> 6; case "七" -> 7; case "八" -> 8; case "九" -> 9; case "十" -> 10;
            default -> null;
        };
    }

    private PlanItemDraft item(int day, String start, String end, String title, String location,
                               String description, BigDecimal cost, int order) {
        CostCategory category = costCategory(title);
        BigDecimal includedCost = category == CostCategory.EXCLUDED ? BigDecimal.ZERO : cost;
        return new PlanItemDraft(day, LocalTime.parse(start), LocalTime.parse(end), title, location,
                description, includedCost.setScale(2, RoundingMode.DOWN), category, order);
    }

    private CostCategory costCategory(String title) {
        if (title.contains("去程交通")) return CostCategory.OUTBOUND_TRANSPORT;
        if (title.contains("返程交通")) return CostCategory.RETURN_TRANSPORT;
        if (title.contains("住宿") || title.contains("酒店")) return CostCategory.ACCOMMODATION;
        return CostCategory.EXCLUDED;
    }

    private BigDecimal dailyBudget(TravelConstraints constraints) {
        return constraints.budget().divide(BigDecimal.valueOf(constraints.days()), 2, RoundingMode.DOWN);
    }

    private BigDecimal portion(BigDecimal value, String ratio) {
        return value.multiply(new BigDecimal(ratio)).setScale(2, RoundingMode.DOWN);
    }

    private boolean containsAny(String text, String... values) {
        for (String value : values) if (text.contains(value)) return true;
        return false;
    }

    private Set<Integer> allDays(int days) {
        Set<Integer> result = new HashSet<>();
        for (int day = 1; day <= days; day++) result.add(day);
        return result;
    }

    private String paceText(String pace) {
        return switch (pace) {
            case "RELAXED" -> "轻松";
            case "INTENSIVE" -> "紧凑";
            default -> "适中";
        };
    }
}
