package cn.elderpulse.modules.health.model.request;

import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PastOrPresent;
import jakarta.validation.constraints.Positive;
import java.math.BigDecimal;
import java.time.OffsetDateTime;

public record HealthRecordCreateRequest(@NotBlank String metric, @NotNull @Positive @Digits(integer=8, fraction=2) BigDecimal value,
                    @NotBlank String unit, @NotNull @PastOrPresent OffsetDateTime measuredAt,
                    boolean confirmDuplicate) {}
