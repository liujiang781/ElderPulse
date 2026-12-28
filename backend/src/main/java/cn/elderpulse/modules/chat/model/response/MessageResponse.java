package cn.elderpulse.modules.chat.model.response;

import com.fasterxml.jackson.annotation.JsonInclude;
import java.time.LocalDateTime;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@JsonInclude(JsonInclude.Include.NON_NULL)
public class MessageResponse {
    private String messageId;
    private String senderId;
    private String receiverId;
    private String type;
    private String text;
    private String attachmentId;
    private LocalDateTime createdAt;
}
