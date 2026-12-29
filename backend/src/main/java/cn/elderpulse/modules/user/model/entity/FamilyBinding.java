package cn.elderpulse.modules.user.model.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@TableName("family_binding")
public class FamilyBinding {
    @TableId(type = IdType.AUTO)
    private Long bindingId;
    private Long familyUserId;
    private Long elderUserId;
    private Integer status;
}
