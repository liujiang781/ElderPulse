package cn.elderpulse.modules.notice.model.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record NoticeRequest(@NotBlank @Size(max=100) String title, @NotBlank @Size(max=10000) String content) {}
