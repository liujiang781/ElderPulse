package cn.elderpulse.modules.health.model.response;

import com.fasterxml.jackson.annotation.JsonInclude;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@JsonInclude(JsonInclude.Include.NON_NULL)
public class HealthRecordResponse {
    private String recordId;
    private String metric;
    private BigDecimal value;
    private String unit;
    private LocalDateTime measuredAt;
    private String source;
    private Integer abnormal;
}
