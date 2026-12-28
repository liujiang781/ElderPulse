package cn.elderpulse.modules.health.model.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.time.LocalDate;
import java.time.LocalDateTime;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@TableName("health_report")
public class HealthReport {
    @TableId(type = IdType.AUTO)
    private Long reportId;
    private Long elderUserId;
    private Long doctorUserId;
    private LocalDate periodStart;
    private LocalDate periodEnd;
    private String summary;
    private String suggestion;
    private Long receiverId;
    private String status;
    private LocalDateTime sentAt;
}
