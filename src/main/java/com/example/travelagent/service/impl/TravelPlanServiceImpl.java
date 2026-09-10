package com.example.travelagent.service.impl;

import com.example.travelagent.ai.TravelPlanEvaluator;
import com.example.travelagent.ai.TravelPlannerAgent;
import com.example.travelagent.domain.entity.ConversationMessageEntity;
import com.example.travelagent.domain.entity.TravelPlanEntity;
import com.example.travelagent.domain.entity.TravelPlanItemEntity;
import com.example.travelagent.domain.enums.PlanStatus;
import com.example.travelagent.domain.enums.CostCategory;
import com.example.travelagent.domain.model.EvaluationResult;
import com.example.travelagent.domain.model.PlanDraft;
import com.example.travelagent.domain.model.PlanItemDraft;
import com.example.travelagent.domain.model.TravelConstraints;
import com.example.travelagent.dto.request.AdjustTravelPlanRequest;
import com.example.travelagent.dto.request.CreateTravelPlanRequest;
import com.example.travelagent.dto.response.PlanItemResponse;
import com.example.travelagent.dto.response.TravelPlanResponse;
import com.example.travelagent.exception.PlanNotFoundException;
import com.example.travelagent.integration.railway.RoundTripTransportResult;
import com.example.travelagent.integration.railway.TransportQueryRecorder;
import com.example.travelagent.mapper.ConversationMessageMapper;
import com.example.travelagent.mapper.TravelPlanItemMapper;
import com.example.travelagent.mapper.TravelPlanMapper;
import com.example.travelagent.service.TravelPlanService;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.function.Supplier;

@Service
public class TravelPlanServiceImpl implements TravelPlanService {

    private static final Pattern DATE_PATTERN = Pattern.compile("(20\\d{2}-\\d{2}-\\d{2})");
    private static final Pattern BUDGET_PATTERN = Pattern.compile("预算(?:是|为)?\\s*(\\d+(?:\\.\\d+)?)");
    private static final Pattern TRAVELERS_PATTERN = Pattern.compile("(\\d+)\\s*人");
    private static final Pattern ROUTE_PATTERN = Pattern.compile("从(.{1,20}?)(?:出发)?(?:到|去)(.{1,20}?)(?:[，,。；;]|$)");
    private static final Pattern DAY_PATTERN = Pattern.compile("第([一二三四五六七八九十\\d]+)天");

    private final TravelPlanMapper planMapper;
    private final TravelPlanItemMapper itemMapper;
    private final ConversationMessageMapper messageMapper;
    private final TravelPlannerAgent plannerAgent;
    private final TravelPlanEvaluator evaluator;
    private final ObjectMapper objectMapper;
    private final TransportQueryRecorder transportQueryRecorder;
    private final int maxRefinementRounds;

    public TravelPlanServiceImpl(
            TravelPlanMapper planMapper,
            TravelPlanItemMapper itemMapper,
            ConversationMessageMapper messageMapper,
            TravelPlannerAgent plannerAgent,
            TravelPlanEvaluator evaluator,
            ObjectMapper objectMapper,
            TransportQueryRecorder transportQueryRecorder,
            @Value("${travel.ai.max-refinement-rounds:2}") int maxRefinementRounds) {
        this.planMapper = planMapper;
        this.itemMapper = itemMapper;
        this.messageMapper = messageMapper;
        this.plannerAgent = plannerAgent;
        this.evaluator = evaluator;
        this.objectMapper = objectMapper;
        this.transportQueryRecorder = transportQueryRecorder;
        this.maxRefinementRounds = maxRefinementRounds;
    }

    @Override
    @Transactional
    public TravelPlanResponse create(CreateTravelPlanRequest request) {
        TravelConstraints parsed = parseConstraints(request.message(), null);
        TravelConstraints constraints = new TravelConstraints(
                prefer(request.origin(), parsed.origin()),
                prefer(request.destination(), parsed.destination()),
                request.startDate() != null ? request.startDate() : parsed.startDate(),
                request.endDate() != null ? request.endDate() : parsed.endDate(),
                request.budget() != null ? request.budget() : parsed.budget(),
                request.travelers() != null ? request.travelers() : parsed.travelers(),
                request.interests() != null ? request.interests() : parsed.interests(),
                prefer(request.pace(), parsed.pace()),
                request.restrictions() != null ? request.restrictions() : parsed.restrictions());

        TravelPlanEntity entity = new TravelPlanEntity();
        entity.setSessionId(request.sessionId());
        entity.setVersionNo(1);
        entity.setConstraintsJson(toJson(constraints));
        entity.setStatus(PlanStatus.NEED_MORE_INFO.name());
        planMapper.insert(entity);
        saveMessage(entity, "USER", request.message());

        List<String> missing = constraints.missingFields();
        if (!missing.isEmpty()) {
            List<String> questions = questionsFor(missing);
            entity.setValidationMessage(String.join("；", questions));
            planMapper.update(entity);
            saveMessage(entity, "ASSISTANT", String.join("；", questions));
            return toResponse(entity, constraints, questions, List.of(), List.of());
        }
        return generateAndPersist(entity, constraints);
    }

    @Override
    @Transactional
    public TravelPlanResponse adjust(Long planId, AdjustTravelPlanRequest request) {
        TravelPlanEntity entity = findPlan(planId);
        TravelConstraints currentConstraints = fromJson(entity.getConstraintsJson(), TravelConstraints.class);
        TravelConstraints constraints = parseConstraints(request.message(), currentConstraints);
        entity.setConstraintsJson(toJson(constraints));
        entity.setVersionNo(entity.getVersionNo() + 1);
        saveMessage(entity, "USER", request.message());

        List<String> missing = constraints.missingFields();
        if (!missing.isEmpty()) {
            List<String> questions = questionsFor(missing);
            entity.setStatus(PlanStatus.NEED_MORE_INFO.name());
            entity.setValidationMessage(String.join("；", questions));
            planMapper.update(entity);
            saveMessage(entity, "ASSISTANT", String.join("；", questions));
            return toResponse(entity, constraints, questions, List.of(), itemMapper.findByPlanId(planId));
        }

        List<TravelPlanItemEntity> currentItems = itemMapper.findByPlanId(planId);
        if (currentItems.isEmpty() || !PlanStatus.READY.name().equals(entity.getStatus())) {
            return generateAndPersist(entity, constraints);
        }

        Integer requestedDay = extractDay(request.message());
        if (requestedDay != null && (requestedDay < 1 || requestedDay > constraints.days())) {
            throw new IllegalArgumentException("当前行程只有 " + constraints.days() + " 天，无法修改第 " + requestedDay + " 天");
        }

        PlanDraft currentDraft = toDraft(entity, currentItems);
        PlanningPair planning = captureTransportQuery(entity, () -> {
            PlanDraft revised = plannerAgent.revise(constraints, currentDraft, request.message());
            return new PlanningPair(revised, evaluateAndRefine(constraints, revised));
        });
        PlanDraft revised = planning.revised();
        PlanDraft refined = planning.refined();
        EvaluationResult evaluation = evaluator.evaluate(constraints, refined);
        if (!evaluation.valid()) {
            return markInfeasible(entity, constraints, refined, evaluation.reasons());
        }

        Set<Integer> affectedDays = revised.affectedDays().isEmpty()
                ? allDays(constraints.days()) : revised.affectedDays();
        for (Integer day : affectedDays) {
            itemMapper.deleteByPlanIdAndDay(planId, day);
        }
        refined.items().stream()
                .filter(item -> affectedDays.contains(item.dayNumber()))
                .forEach(item -> itemMapper.insert(toEntity(planId, item)));

        entity.setStatus(PlanStatus.READY.name());
        entity.setSummary(refined.summary());
        entity.setTotalEstimatedCost(evaluator.evaluate(constraints,
                toDraft(entity, itemMapper.findByPlanId(planId))).totalCost());
        entity.setValidationMessage(null);
        planMapper.update(entity);
        saveMessage(entity, "ASSISTANT", entity.getSummary());
        return toResponse(entity, constraints, List.of(), List.of(), itemMapper.findByPlanId(planId));
    }

    @Override
    @Transactional(readOnly = true)
    public TravelPlanResponse getById(Long planId) {
        TravelPlanEntity entity = findPlan(planId);
        TravelConstraints constraints = fromJson(entity.getConstraintsJson(), TravelConstraints.class);
        List<String> reasons = PlanStatus.INFEASIBLE.name().equals(entity.getStatus())
                && entity.getValidationMessage() != null ? List.of(entity.getValidationMessage().split("；")) : List.of();
        List<String> questions = PlanStatus.NEED_MORE_INFO.name().equals(entity.getStatus())
                ? questionsFor(constraints.missingFields()) : List.of();
        return toResponse(entity, constraints, questions, reasons, itemMapper.findByPlanId(planId));
    }

    private TravelPlanResponse generateAndPersist(TravelPlanEntity entity, TravelConstraints constraints) {
        PlanDraft feasibilityDraft = new PlanDraft("当前约束无法生成可执行行程", List.of(), Set.of());
        EvaluationResult feasibility = evaluator.evaluate(constraints, feasibilityDraft);
        if (!feasibility.valid()) {
            return markInfeasible(entity, constraints, feasibilityDraft, feasibility.reasons());
        }

        PlanDraft refined = captureTransportQuery(entity, () -> {
            PlanDraft draft = plannerAgent.generate(constraints);
            return evaluateAndRefine(constraints, draft);
        });
        EvaluationResult evaluation = evaluator.evaluate(constraints, refined);
        if (!evaluation.valid()) {
            return markInfeasible(entity, constraints, refined, evaluation.reasons());
        }

        itemMapper.deleteByPlanId(entity.getId());
        refined.items().forEach(item -> itemMapper.insert(toEntity(entity.getId(), item)));
        entity.setStatus(PlanStatus.READY.name());
        entity.setSummary(refined.summary());
        entity.setTotalEstimatedCost(evaluation.totalCost());
        entity.setValidationMessage(null);
        planMapper.update(entity);
        saveMessage(entity, "ASSISTANT", refined.summary());
        return toResponse(entity, constraints, List.of(), List.of(), itemMapper.findByPlanId(entity.getId()));
    }

    private PlanDraft evaluateAndRefine(TravelConstraints constraints, PlanDraft initial) {
        PlanDraft current = initial;
        for (int round = 0; round < maxRefinementRounds; round++) {
            EvaluationResult evaluation = evaluator.evaluate(constraints, current);
            if (evaluation.valid()) return current;
            current = plannerAgent.refine(constraints, current, evaluation.reasons());
        }
        return current;
    }

    private TravelPlanResponse markInfeasible(TravelPlanEntity entity, TravelConstraints constraints,
                                              PlanDraft draft, List<String> reasons) {
        entity.setStatus(PlanStatus.INFEASIBLE.name());
        entity.setSummary(draft.summary());
        entity.setTotalEstimatedCost(evaluator.evaluate(constraints, draft).totalCost());
        entity.setValidationMessage(String.join("；", reasons));
        planMapper.update(entity);
        saveMessage(entity, "ASSISTANT", "当前条件无法同时满足：" + String.join("；", reasons));
        return toResponse(entity, constraints, List.of(), reasons, itemMapper.findByPlanId(entity.getId()));
    }

    private TravelConstraints parseConstraints(String text, TravelConstraints base) {
        String origin = base == null ? null : base.origin();
        String destination = base == null ? null : base.destination();
        LocalDate startDate = base == null ? null : base.startDate();
        LocalDate endDate = base == null ? null : base.endDate();
        BigDecimal budget = base == null ? null : base.budget();
        Integer travelers = base == null ? 1 : base.travelers();
        Set<String> interests = new LinkedHashSet<>(base == null ? List.of() : base.interests());
        Set<String> restrictions = new LinkedHashSet<>(base == null ? List.of() : base.restrictions());
        String pace = base == null ? "MODERATE" : base.pace();

        Matcher route = ROUTE_PATTERN.matcher(text);
        if (route.find()) {
            origin = route.group(1).trim();
            destination = route.group(2).trim();
        }
        Matcher dates = DATE_PATTERN.matcher(text);
        if (dates.find()) startDate = LocalDate.parse(dates.group(1));
        if (dates.find()) endDate = LocalDate.parse(dates.group(1));
        Matcher budgetMatcher = BUDGET_PATTERN.matcher(text);
        if (budgetMatcher.find()) budget = new BigDecimal(budgetMatcher.group(1));
        Matcher travelersMatcher = TRAVELERS_PATTERN.matcher(text);
        if (travelersMatcher.find()) travelers = Integer.parseInt(travelersMatcher.group(1));

        for (String candidate : List.of("美食", "自然", "历史", "艺术", "购物", "亲子", "摄影", "徒步", "博物馆")) {
            if (text.contains(candidate)) interests.add(candidate);
        }
        if (containsAny(text, "太赶", "轻松", "慢一点", "放松")) pace = "RELAXED";
        if (containsAny(text, "紧凑", "多安排", "特种兵")) pace = "INTENSIVE";
        if (containsAny(text, "不想去博物馆", "不要博物馆", "不去博物馆")) {
            restrictions.add("不去博物馆");
            interests.remove("博物馆");
        }

        return new TravelConstraints(origin, destination, startDate, endDate, budget, travelers,
                List.copyOf(interests), pace, List.copyOf(restrictions));
    }

    private List<String> questionsFor(List<String> missing) {
        List<String> questions = new ArrayList<>();
        for (String field : missing) {
            questions.add(switch (field) {
                case "origin" -> "请告诉我从哪里出发？";
                case "destination" -> "你想去哪个目的地？";
                case "startDate" -> "计划哪一天出发？请使用 YYYY-MM-DD。";
                case "endDate" -> "计划哪一天结束？请使用 YYYY-MM-DD。";
                case "budget" -> "这次旅行的总预算是多少？";
                default -> "请补充 " + field + "。";
            });
        }
        return questions;
    }

    private TravelPlanResponse toResponse(TravelPlanEntity entity, TravelConstraints constraints,
                                          List<String> questions, List<String> reasons,
                                          List<TravelPlanItemEntity> items) {
        List<PlanItemResponse> itemResponses = items.stream().map(item -> new PlanItemResponse(
                item.getId(), item.getDayNumber(), item.getStartTime(), item.getEndTime(), item.getTitle(),
                item.getLocation(), item.getDescription(), item.getEstimatedCost(), item.getCostCategory(),
                item.getSortOrder())).toList();
        RoundTripTransportResult transportDetails = entity.getTransportDetailsJson() == null
                || entity.getTransportDetailsJson().isBlank()
                ? null : fromJson(entity.getTransportDetailsJson(), RoundTripTransportResult.class);
        return new TravelPlanResponse(entity.getId(), entity.getSessionId(), entity.getStatus(),
                entity.getVersionNo(), constraints, entity.getSummary(), entity.getTotalEstimatedCost(),
                questions, reasons, transportDetails, itemResponses);
    }

    private PlanDraft toDraft(TravelPlanEntity plan, List<TravelPlanItemEntity> items) {
        return new PlanDraft(plan.getSummary(), items.stream().map(item -> new PlanItemDraft(
                item.getDayNumber(), item.getStartTime(), item.getEndTime(), item.getTitle(), item.getLocation(),
                item.getDescription(), item.getEstimatedCost(), parseCostCategory(item.getCostCategory()),
                item.getSortOrder())).toList(), Set.of());
    }

    private TravelPlanItemEntity toEntity(Long planId, PlanItemDraft item) {
        TravelPlanItemEntity entity = new TravelPlanItemEntity();
        entity.setPlanId(planId);
        entity.setDayNumber(item.dayNumber());
        entity.setStartTime(item.startTime());
        entity.setEndTime(item.endTime());
        entity.setTitle(item.title());
        entity.setLocation(item.location());
        entity.setDescription(item.description());
        entity.setEstimatedCost(item.estimatedCost() == null ? BigDecimal.ZERO : item.estimatedCost());
        entity.setCostCategory(item.costCategory().name());
        entity.setSortOrder(item.sortOrder());
        return entity;
    }

    private CostCategory parseCostCategory(String value) {
        if (value == null || value.isBlank()) return CostCategory.EXCLUDED;
        try {
            return CostCategory.valueOf(value);
        } catch (IllegalArgumentException ex) {
            return CostCategory.EXCLUDED;
        }
    }

    private void saveMessage(TravelPlanEntity plan, String role, String content) {
        ConversationMessageEntity message = new ConversationMessageEntity();
        message.setSessionId(plan.getSessionId());
        message.setPlanId(plan.getId());
        message.setRole(role);
        message.setContent(content);
        messageMapper.insert(message);
    }

    private TravelPlanEntity findPlan(Long id) {
        return planMapper.findById(id).orElseThrow(() -> new PlanNotFoundException(id));
    }

    private String toJson(Object value) {
        try {
            return objectMapper.writeValueAsString(value);
        } catch (JsonProcessingException ex) {
            throw new IllegalStateException("无法序列化旅行约束", ex);
        }
    }

    private <T> T fromJson(String value, Class<T> type) {
        try {
            return objectMapper.readValue(value, type);
        } catch (JsonProcessingException ex) {
            throw new IllegalStateException("无法读取旅行约束", ex);
        }
    }

    private String prefer(String first, String second) {
        return first == null || first.isBlank() ? second : first;
    }

    private boolean containsAny(String text, String... candidates) {
        String normalized = text.toLowerCase(Locale.ROOT);
        for (String candidate : candidates) if (normalized.contains(candidate.toLowerCase(Locale.ROOT))) return true;
        return false;
    }

    private Integer extractDay(String text) {
        Matcher matcher = DAY_PATTERN.matcher(text);
        if (!matcher.find()) return null;
        String value = matcher.group(1);
        if (value.chars().allMatch(Character::isDigit)) return Integer.parseInt(value);
        return switch (value) {
            case "一" -> 1; case "二" -> 2; case "三" -> 3; case "四" -> 4; case "五" -> 5;
            case "六" -> 6; case "七" -> 7; case "八" -> 8; case "九" -> 9; case "十" -> 10;
            default -> null;
        };
    }

    private Set<Integer> allDays(int days) {
        Set<Integer> result = new LinkedHashSet<>();
        for (int i = 1; i <= days; i++) result.add(i);
        return result;
    }

    private <T> T captureTransportQuery(TravelPlanEntity entity, Supplier<T> operation) {
        transportQueryRecorder.clear();
        try {
            return operation.get();
        } finally {
            transportQueryRecorder.take().ifPresent(result ->
                    entity.setTransportDetailsJson(toJson(result)));
        }
    }

    private record PlanningPair(PlanDraft revised, PlanDraft refined) {
    }
}
