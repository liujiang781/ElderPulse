package cn.elderpulse.modules.user.model.request;

import cn.elderpulse.modules.user.enums.RelationType;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

public record RelationBindRequest(@Positive long userId, @NotNull RelationType type) {}
