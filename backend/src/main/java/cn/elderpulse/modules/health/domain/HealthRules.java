package cn.elderpulse.modules.health.domain;

import jakarta.validation.constraints.Positive;
import java.math.BigDecimal;
import java.time.Duration;
import java.util.Collection;

// 纯业务规则不访问数据库，录入、设备导入和单元测试可以共用同一套判断。
public final class HealthRules {
    private HealthRules() {}

    public enum Alert { LOW, NORMAL, HIGH, UNASSESSED }
    public enum Match { NEW, POSSIBLE_DUPLICATE, CONFLICT }

    public record Range(@Positive BigDecimal lower, @Positive BigDecimal upper) {
        public Range {
            if (lower == null || upper == null || lower.compareTo(upper) > 0) {
                throw new IllegalArgumentException("上下限缺失或顺序错误");
            }
        }
    }

    public static Alert evaluate(BigDecimal value, Range personal, Range fallback) {
        Range range = personal != null ? personal : fallback;
        // 无配置时不能把一条未评估的记录标成正常。等于边界仍在区间内。
        if (range == null) return Alert.UNASSESSED;
        if (value.compareTo(range.lower()) < 0) return Alert.LOW;
        if (value.compareTo(range.upper()) > 0) return Alert.HIGH;
        return Alert.NORMAL;
    }

    public static Match compare(Measurement input, Collection<Measurement> recent, Duration window) {
        if (window.isNegative()) throw new IllegalArgumentException("时间窗口不能为负");
        Match result = Match.NEW;
        for (Measurement old : recent) {
            if (old.elderId() != input.elderId() || old.metric() != input.metric()) continue;
            Duration gap = Duration.between(old.measuredAt(), input.measuredAt()).abs();
            if (gap.compareTo(window) > 0) continue;
            // 跨来源也要检查。数值冲突优先提示，任何情况下都不自动覆盖历史数据。
            if (old.value().compareTo(input.value()) != 0) return Match.CONFLICT;
            result = Match.POSSIBLE_DUPLICATE;
        }
        return result;
    }
}
