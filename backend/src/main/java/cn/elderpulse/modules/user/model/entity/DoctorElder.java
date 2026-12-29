package cn.elderpulse.modules.user.model.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@TableName("doctor_elder")
public class DoctorElder {
    @TableId(type = IdType.AUTO)
    private Long assignmentId;
    private Long doctorUserId;
    private Long elderUserId;
    private Integer status;
}
