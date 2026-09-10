package com.example.travelagent.service;

import com.example.travelagent.domain.model.CoreBudgetResult;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;

@Service
public class CoreBudgetCalculator {

    private static final List<String> EXCLUDED_COSTS = List.of(
            "餐饮", "景点门票", "市内交通", "购物", "保险", "其他娱乐"
    );

    public CoreBudgetResult calculate(
            BigDecimal outboundFarePerTraveler,
            BigDecimal returnFarePerTraveler,
            int travelers,
            BigDecimal nightlyRoomPrice,
            int nights,
            int rooms
    ) {
        requireNonNegative(outboundFarePerTraveler, "去程单价");
        requireNonNegative(returnFarePerTraveler, "返程单价");
        requireNonNegative(nightlyRoomPrice, "每晚房价");
        if (travelers < 1 || nights < 1 || rooms < 1) {
            throw new IllegalArgumentException("人数、住宿晚数和房间数都必须大于0");
        }

        BigDecimal outbound = outboundFarePerTraveler.multiply(BigDecimal.valueOf(travelers));
        BigDecimal inbound = returnFarePerTraveler.multiply(BigDecimal.valueOf(travelers));
        BigDecimal accommodation = nightlyRoomPrice
                .multiply(BigDecimal.valueOf(nights))
                .multiply(BigDecimal.valueOf(rooms));
        BigDecimal total = outbound.add(inbound).add(accommodation);

        return new CoreBudgetResult(money(outbound), money(inbound), money(accommodation),
                money(total), "CNY", EXCLUDED_COSTS);
    }

    private void requireNonNegative(BigDecimal value, String field) {
        if (value == null || value.signum() < 0) {
            throw new IllegalArgumentException(field + "不能为空或小于0");
        }
    }

    private BigDecimal money(BigDecimal value) {
        return value.setScale(2, RoundingMode.HALF_UP);
    }
}
