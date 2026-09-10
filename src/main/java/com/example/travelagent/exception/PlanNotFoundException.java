package com.example.travelagent.exception;

public class PlanNotFoundException extends RuntimeException {
    public PlanNotFoundException(Long planId) {
        super("旅行方案不存在：" + planId);
    }
}
