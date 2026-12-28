package cn.elderpulse.modules.user.model.request;

import cn.elderpulse.security.Role;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record UserCreateRequest(@NotBlank @Size(max=50) String username, @NotBlank @Size(min=8, max=72) String password,
              @NotBlank @Size(max=50) String displayName, @NotNull Role role) {}
