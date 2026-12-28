package cn.elderpulse.modules.health.model.response;

import java.math.BigDecimal;
import java.util.List;

public record HealthStatsResponse(List<HealthPointResponse> points, int count, BigDecimal average, long abnormalCount, String unit) {}
