package cn.elderpulse.modules.health.model.response;

import java.math.BigDecimal;

public record ThresholdResponse(BigDecimal lower, BigDecimal upper) {}
