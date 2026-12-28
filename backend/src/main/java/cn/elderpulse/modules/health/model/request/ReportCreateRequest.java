package cn.elderpulse.modules.health.model.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

public record ReportCreateRequest(@NotBlank String start, @NotBlank String end, @NotBlank @Size(max=2000) String advice,
              @Positive long recipientId, String metric) {}
