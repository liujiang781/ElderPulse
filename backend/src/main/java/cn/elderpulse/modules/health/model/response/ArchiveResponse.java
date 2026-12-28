package cn.elderpulse.modules.health.model.response;

import java.math.BigDecimal;

public record ArchiveResponse(String medicalHistory, String allergyHistory,
                              String bloodType, BigDecimal heightCm) {}
