package cn.elderpulse.modules.health.model.response;

import java.time.LocalDate;

public record ReportDraftResponse(String reportId, LocalDate start, LocalDate end, String advice) {}
