package cn.elderpulse.modules.health.model.response;

import com.fasterxml.jackson.annotation.JsonInclude;
import java.time.LocalDate;
import java.time.LocalDateTime;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@JsonInclude(JsonInclude.Include.NON_NULL)
public class ReportResponse {
    private String reportId;
    private LocalDate startDate;
    private LocalDate endDate;
    private String summary;
    private String advice;
    private String status;
    private String recipientId;
    private LocalDateTime sentAt;
}
