package cn.elderpulse.modules.health.model.request;

import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;

public record ArchiveRequest(@Size(max=500) String medicalHistory, @Size(max=500) String allergyHistory,
               @Size(max=10) String bloodType, @Positive @Digits(integer=4, fraction=1) BigDecimal heightCm) {}
