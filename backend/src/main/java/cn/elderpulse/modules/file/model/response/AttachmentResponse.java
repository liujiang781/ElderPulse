package cn.elderpulse.modules.file.model.response;

import java.util.UUID;

public record AttachmentResponse(UUID attachmentId, String mediaType, long size) {}
