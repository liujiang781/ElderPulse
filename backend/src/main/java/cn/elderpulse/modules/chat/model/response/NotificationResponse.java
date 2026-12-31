package cn.elderpulse.modules.chat.model.response;

import com.fasterxml.jackson.annotation.JsonInclude;
import java.time.LocalDateTime;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@JsonInclude(JsonInclude.Include.NON_NULL)
public class NotificationResponse {
    private String notificationId;
    private String title;
    private String detail;
    private String bizType;
    private String bizId;
    private Integer isRead;
    private LocalDateTime createdAt;
}
