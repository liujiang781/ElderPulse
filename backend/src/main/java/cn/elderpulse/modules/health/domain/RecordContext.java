package cn.elderpulse.modules.health.domain;

import java.math.BigDecimal;
import cn.elderpulse.security.Role;
import cn.elderpulse.modules.health.domain.HealthRules.Match;
import cn.elderpulse.modules.health.domain.HealthRules.Range;

// 仅用于同一老人、同一指标、闭区间 ±1 分钟的写入校验。
public record RecordContext(Role actorRole, Long metricId, String metricCode, String unit,
                            BigDecimal inputMin, BigDecimal inputMax,
                            BigDecimal lowerLimit, BigDecimal upperLimit,
                            BigDecimal minValue, BigDecimal maxValue) {
    public Range range() {
        return lowerLimit == null ? null : new Range(lowerLimit, upperLimit);
    }

    public Match match(BigDecimal value) {
        if (minValue == null) return Match.NEW;
        // 仅当最小值、最大值都等于新值时，窗口内才没有冲突。
        return minValue.compareTo(value) == 0 && maxValue.compareTo(value) == 0
                ? Match.POSSIBLE_DUPLICATE : Match.CONFLICT;
    }
}
