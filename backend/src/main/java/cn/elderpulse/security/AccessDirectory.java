package cn.elderpulse.security;

import java.util.Optional;

// 数据库接入点。实现时须查询当前有效关系，不能从前端传入的角色或老人编号推断权限。
public interface AccessDirectory {
    Optional<Role> activeRole(long userId);
    boolean ownsProfile(long userId, long elderId);
    boolean isBoundFamily(long userId, long elderId);
    boolean isAssignedDoctor(long userId, long elderId);
    // 既要属于会话，也要与该会话对应的老人保持有效关系。
    boolean canUseConversation(long userId, long conversationId);
}
