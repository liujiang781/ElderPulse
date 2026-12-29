package cn.elderpulse.modules.health.domain;

import static cn.elderpulse.modules.health.domain.HealthRules.*;
import static cn.elderpulse.modules.health.domain.Measurement.*;
import static org.junit.jupiter.api.Assertions.*;
import java.math.BigDecimal;
import java.time.*;
import java.util.List;
import org.junit.jupiter.api.Test;

class HealthRulesTest {
    private static final Range RANGE = new Range(BigDecimal.ONE, BigDecimal.TEN);

    @Test void inclusiveLimitsAndPriority() {
        assertEquals(Alert.UNASSESSED, evaluate(BigDecimal.ONE, null, null));
        assertEquals(Alert.LOW, evaluate(BigDecimal.ZERO, null, RANGE));
        assertEquals(Alert.NORMAL, evaluate(BigDecimal.ONE, RANGE, null));
        assertEquals(Alert.NORMAL, evaluate(BigDecimal.TEN, RANGE, null));
        assertEquals(Alert.HIGH, evaluate(BigDecimal.valueOf(11), RANGE, null));
        var custom = new Range(BigDecimal.ONE, BigDecimal.ONE);
        assertEquals(Alert.HIGH, evaluate(BigDecimal.TEN, custom, RANGE));
        assertThrows(IllegalArgumentException.class, () -> new Range(BigDecimal.TEN, BigDecimal.ONE));
    }

    private Measurement sample(long elder, String value, int offset) {
        return new Measurement(elder, Metric.HEART_RATE, new BigDecimal(value),
                OffsetDateTime.parse("2026-01-01T09:00:00+08:00").plusSeconds(offset),
                offset == 0 ? Source.ELDER : Source.FAMILY);
    }

    @Test void onlyCompareSameElderMetricAndTimeWindow() {
        var input = sample(1, "72", 0);
        var window = Duration.ofMinutes(1);
        var other = new Measurement(1, Metric.WEIGHT, BigDecimal.TEN, input.measuredAt(), Source.DOCTOR);
        assertEquals(Match.NEW, compare(input, List.of(other, sample(2,"70",1),sample(1,"72",61)),window));
        var duplicate = sample(1,"72.0",-60);
        assertEquals(Match.POSSIBLE_DUPLICATE, compare(input, List.of(duplicate), window));
        assertEquals(Match.CONFLICT, compare(input, List.of(duplicate, sample(1,"74",3)), window));
    }
}
