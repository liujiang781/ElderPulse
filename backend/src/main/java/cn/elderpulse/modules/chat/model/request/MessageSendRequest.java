package cn.elderpulse.modules.chat.model.request;

import cn.elderpulse.modules.chat.enums.MessageType;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.util.UUID;

public record MessageSendRequest(@NotNull MessageType type, @Size(max=4000) String text, UUID attachmentId) {}
