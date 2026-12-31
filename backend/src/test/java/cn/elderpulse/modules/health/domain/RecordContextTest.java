package cn.elderpulse.modules.health.domain;

import java.math.BigDecimal;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;
import static cn.elderpulse.modules.health.domain.HealthRules.Match.*;

class RecordContextTest {
    private RecordContext context(String... values) {
        var sorted = Stream.of(values).map(BigDecimal::new).sorted().toList();
        return new RecordContext(cn.elderpulse.security.Role.DOCTOR, 1L, "SYS_BP", "mmHg", null, null, null, null,
                sorted.isEmpty() ? null : sorted.get(0),
                sorted.isEmpty() ? null : sorted.get(sorted.size() - 1));
    }

    @Test void extremaPreserveConflictPrecedence() {
        var input = new BigDecimal("141");
        assertEquals(NEW, context().match(input));
        assertEquals(POSSIBLE_DUPLICATE, context("141.00", "141").match(input));
        assertEquals(CONFLICT, context("140", "141").match(input));
        assertEquals(CONFLICT, context("141", "142").match(input));
        assertEquals(CONFLICT, context("140", "141", "142").match(input));
        assertNull(context().range());
    }
}
