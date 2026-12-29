package cn.elderpulse.security;

import cn.dev33.satoken.stp.StpUtil;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;
import java.util.Optional;

@Service
public class AccessGuard {
    private final Optional<AccessDirectory> directory;

    public AccessGuard(Optional<AccessDirectory> directory) {
        this.directory = directory;
    }

    private AccessDirectory directory() {
        // 建表前不提供虚构的授权关系。没有接入目录时，受限操作一律拒绝。
        return directory.orElseThrow(AccessGuard::denied);
    }

    public Role requireRole(Role expected) {
        long userId = StpUtil.getLoginIdAsLong();
        return directory().activeRole(userId).filter(expected::equals).orElseThrow(AccessGuard::denied);
    }

    public Role requireElderAccess(long elderId) {
        return checkElder(StpUtil.getLoginIdAsLong(), elderId);
    }

    // 返回实际角色，供录入业务标记来源；修改医生专属字段还要单独校验 DOCTOR。
    Role checkElder(long userId, long elderId) {
        var data = directory();
        Role role = data.activeRole(userId).orElseThrow(AccessGuard::denied);
        boolean allowed = switch (role) {
            case ELDER -> data.ownsProfile(userId, elderId);
            case FAMILY -> data.isBoundFamily(userId, elderId);
            case DOCTOR -> data.isAssignedDoctor(userId, elderId);
            case ADMIN -> false;
        };
        if (!allowed) throw denied();
        return role;
    }

    public record Conversation(long userId, long peer, long elderId) {}

    public Conversation requireConversation(long peer, long elderId) {
        long userId = StpUtil.getLoginIdAsLong();
        // 双方都必须对指定老人有当前权限，且恰有一方是负责医生。
        Role self = checkElder(userId, elderId);
        Role other = checkElder(peer, elderId);
        if ((self == Role.DOCTOR) == (other == Role.DOCTOR)) throw denied();
        return new Conversation(userId, peer, elderId);
    }

    private static ResponseStatusException denied() {
        return new ResponseStatusException(HttpStatus.FORBIDDEN, "无权访问");
    }
}
