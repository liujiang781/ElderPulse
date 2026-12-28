package cn.elderpulse.modules.health.model.response;

import java.math.BigDecimal;
import java.time.OffsetDateTime;

public record HealthPointResponse(OffsetDateTime measuredAt, BigDecimal value, String source, boolean abnormal) {}
