package cn.elderpulse.modules.user.model.entity;

import cn.elderpulse.security.Role;
import com.baomidou.mybatisplus.annotation.*;
import com.fasterxml.jackson.annotation.JsonIgnore;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@TableName("sys_user")
public class UserAccount {
    @TableId(type = IdType.AUTO)
    private Long userId;
    private String username;
    @JsonIgnore
    private String passwordHash;
    private String realName;
    private Role role;
    private Integer status;
}
