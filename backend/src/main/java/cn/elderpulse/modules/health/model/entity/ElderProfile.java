package cn.elderpulse.modules.health.model.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.math.BigDecimal;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@TableName("elder_profile")
public class ElderProfile {
    @TableId(type = IdType.AUTO)
    private Long profileId;
    private Long elderUserId;
    private String medicalHistory;
    private String allergyHistory;
    private String bloodType;
    private BigDecimal heightCm;
    private Long updatedBy;
}
