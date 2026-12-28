package cn.elderpulse.modules.health.model.request;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.time.LocalDate;

public record ReportDraftRequest(@NotNull LocalDate start, @NotNull LocalDate end,
                                 @Size(max = 2000) String advice) {}
