package cn.elderpulse.modules.chat.model.response;

import java.time.LocalDateTime;

public record MessageSentResponse(String messageId, LocalDateTime createdAt) {}
