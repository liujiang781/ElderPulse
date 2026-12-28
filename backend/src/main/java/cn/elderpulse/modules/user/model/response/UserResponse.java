package cn.elderpulse.modules.user.model.response;

import cn.elderpulse.modules.user.model.entity.UserAccount;
import cn.elderpulse.security.Role;

public record UserResponse(String userId, String username, String displayName, Role role, boolean enabled) {
    public static UserResponse of(UserAccount u) {
        return new UserResponse(u.getUserId().toString(), u.getUsername(), u.getRealName(), u.getRole(), u.getStatus()==1);
    }
}
