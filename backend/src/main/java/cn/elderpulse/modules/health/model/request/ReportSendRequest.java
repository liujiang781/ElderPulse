package cn.elderpulse.modules.health.model.request;

import jakarta.validation.constraints.Positive;

public record ReportSendRequest(@Positive long recipientId) {}
