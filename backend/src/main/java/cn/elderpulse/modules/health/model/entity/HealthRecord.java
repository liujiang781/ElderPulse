package cn.elderpulse.modules.health.model.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@TableName("health_record")
public class HealthRecord {
    @TableId(type = IdType.AUTO)
    private Long recordId;
    private Long elderUserId;
    private Long metricId;
    private BigDecimal metricValue;
    private LocalDateTime measuredAt;
    private String source;
    private Long enteredBy;
    private Boolean isAbnormal;
    private LocalDateTime voidedAt;
}
