package cn.elderpulse.security;

import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Profile;
import cn.elderpulse.modules.user.mapper.UserMapper;
import cn.elderpulse.modules.user.model.entity.UserAccount;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import org.springframework.stereotype.Component;

@Component
@Profile("mysql")
@RequiredArgsConstructor
public class DatabaseAccessDirectory implements AccessDirectory {
    private final UserMapper users;

    @Override
    public Optional<Role> activeRole(long id) {
        return Optional.ofNullable(users.selectOne(Wrappers.<UserAccount>lambdaQuery()
                .select(UserAccount::getRole).eq(UserAccount::getUserId, id).eq(UserAccount::getStatus, 1)))
                .map(UserAccount::getRole);
    }

    public boolean ownsProfile(long userId, long elderId) {
        return userId == elderId;
    }

    public boolean isBoundFamily(long id, long elder) {
        return users.boundFamily(id, elder);
    }

    public boolean isAssignedDoctor(long id, long elder) {
        return users.assignedDoctor(id, elder);
    }

    // 表中以发送人和接收人表示私聊，会话编号采用当前用户视角的对方账号 ID。
    public boolean canUseConversation(long id, long peer) {
        Role first = activeRole(id).orElse(null);
        Role second = activeRole(peer).orElse(null);
        if (first != Role.DOCTOR && second != Role.DOCTOR) return false;
        long doctor = first == Role.DOCTOR ? id : peer;
        long other = first == Role.DOCTOR ? peer : id;
        Role role = first == Role.DOCTOR ? second : first;
        if (role == Role.ELDER) return isAssignedDoctor(doctor, other);
        return role == Role.FAMILY && users.sharedElder(doctor, other);
    }
}
