package cn.elderpulse.modules.health.model.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.math.BigDecimal;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@TableName("threshold_config")
public class ThresholdConfig {
    @TableId(type = IdType.AUTO)
    private Long configId;
    private Long elderUserId;
    private Long metricId;
    private BigDecimal lowerLimit;
    private BigDecimal upperLimit;
    private Long setBy;
}
