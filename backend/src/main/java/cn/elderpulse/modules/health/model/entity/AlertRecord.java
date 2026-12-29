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
@TableName("alert_record")
public class AlertRecord {
    @TableId(type = IdType.AUTO)
    private Long alertId;
    private Long recordId;
    private Long elderUserId;
    private Long metricId;
    private BigDecimal metricValue;
    private String alertType;
    private String status;
    private Long handledBy;
    private LocalDateTime handledAt;
    private LocalDateTime createdAt;
}
