package cn.elderpulse.modules.user.model.response;

import cn.elderpulse.security.Role;

public record LoginResponse(String accessToken, long expiresIn, String userId, Role role) {}
