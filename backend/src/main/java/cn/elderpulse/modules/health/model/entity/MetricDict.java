package cn.elderpulse.modules.health.model.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.math.BigDecimal;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@TableName("metric_dict")
public class MetricDict {
    @TableId(type = IdType.AUTO)
    private Long metricId;
    private String metricCode;
    private String metricName;
    private String unit;
    private BigDecimal inputMin;
    private BigDecimal inputMax;
    private Integer status;
}
