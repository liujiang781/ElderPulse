package cn.elderpulse.modules.chat.model.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.time.LocalDateTime;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@TableName("notification")
public class Notification {
    @TableId(type = IdType.AUTO)
    private Long notificationId;
    private Long userId;
    private String title;
    private String bizType;
    private Long bizId;
    private Boolean isRead;
    private LocalDateTime createdAt;
}
