package cn.elderpulse.modules.health.domain;

import jakarta.validation.constraints.*;
import java.math.BigDecimal;
import java.time.OffsetDateTime;

public record Measurement(@Positive long elderId, @NotNull Metric metric,
                          @NotNull @Positive BigDecimal value,
                          @NotNull @PastOrPresent OffsetDateTime measuredAt,
                          @NotNull Source source) {
    // 收缩压和舒张压分别比较。后续持久化时用同一批次号关联两条记录。
    public enum Metric {
        SYSTOLIC("mmHg"), DIASTOLIC("mmHg"), GLUCOSE("mmol/L"),
        HEART_RATE("bpm"), WEIGHT("kg"), TEMPERATURE("℃"), SPO2("%");

        public final String unit;
        Metric(String unit) { this.unit = unit; }
    }

    public enum Source { ELDER, FAMILY, DOCTOR, DEVICE }
}
