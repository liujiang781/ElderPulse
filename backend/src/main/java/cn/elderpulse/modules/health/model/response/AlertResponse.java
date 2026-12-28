package cn.elderpulse.modules.health.model.response;

import com.fasterxml.jackson.annotation.JsonInclude;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@JsonInclude(JsonInclude.Include.NON_NULL)
public class AlertResponse {
    private String alertId;
    private String recordId;
    private String metric;
    private BigDecimal metricValue;
    private String unit;
    private String alertType;
    private String status;
    private LocalDateTime createdAt;
}
