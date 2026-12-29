package cn.elderpulse.modules.chat.model.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.time.LocalDateTime;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@TableName("chat_message")
public class ChatMessage {
    @TableId(type = IdType.AUTO)
    private Long messageId;
    private Long elderUserId;
    private Long senderId;
    private Long receiverId;
    private String contentType;
    private String content;
    private String attachmentUrl;
    private LocalDateTime createdAt;
}
