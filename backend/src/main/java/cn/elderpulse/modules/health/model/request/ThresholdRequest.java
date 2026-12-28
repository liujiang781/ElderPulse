package cn.elderpulse.modules.health.model.request;

import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import java.math.BigDecimal;

public record ThresholdRequest(@NotNull @Positive @Digits(integer=8, fraction=2) BigDecimal lower,
              @NotNull @Positive @Digits(integer=8, fraction=2) BigDecimal upper) {}
