package cn.elderpulse.modules.user.service.impl;

import cn.dev33.satoken.stp.StpUtil;
import cn.elderpulse.common.*;
import cn.elderpulse.modules.user.model.request.LoginRequest;
import cn.elderpulse.modules.user.model.request.UserCreateRequest;
import cn.elderpulse.modules.user.model.request.UserStatusRequest;
import cn.elderpulse.modules.user.model.entity.UserAccount;
import cn.elderpulse.modules.user.mapper.UserMapper;
import cn.elderpulse.modules.user.service.AccountService;
import cn.elderpulse.modules.user.model.response.LoginResponse;
import cn.elderpulse.modules.user.model.response.UserResponse;
import cn.elderpulse.security.*;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import java.nio.charset.StandardCharsets;
import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Profile;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

@Service
@Profile("mysql")
@RequiredArgsConstructor
public class AccountServiceImpl implements AccountService {
    private final UserMapper users;
    private final AccessGuard guard;
    private final PasswordEncoder encoder;

    @Override
    public LoginResponse login(LoginRequest input) {
        var user = users.selectOne(Wrappers.<UserAccount>lambdaQuery()
                .eq(UserAccount::getUsername, input.username().trim()));
        if (user == null || user.getStatus()!=1 || input.password().getBytes(StandardCharsets.UTF_8).length>72
                || !encoder.matches(input.password(), user.getPasswordHash())) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "账号或密码错误，或账号不可用");
        }
        StpUtil.login(user.getUserId());
        return new LoginResponse(StpUtil.getTokenValue(), StpUtil.getTokenTimeout(),
                user.getUserId().toString(), user.getRole());
    }

    @Override
    public UserResponse me() {
        return UserResponse.of(users.selectById(StpUtil.getLoginIdAsLong()));
    }

    @Override
    public void logout() {
        StpUtil.logout();
    }

    @Override
    public PageResult<UserResponse> list(Role role, PageQuery query) {
        guard.requireRole(Role.ADMIN);
        var page = users.selectPage(query.<UserAccount>toPage(), Wrappers.<UserAccount>lambdaQuery()
                .eq(role!=null, UserAccount::getRole, role).orderByAsc(UserAccount::getUserId));
        return new PageResult<>(page.getRecords().stream().map(UserResponse::of).toList(), page.getTotal());
    }

    @Override
    public UserResponse create(UserCreateRequest input) {
        guard.requireRole(Role.ADMIN);
        if (input.password().getBytes(StandardCharsets.UTF_8).length > 72) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "密码超过 72 字节");
        }
        var user = new UserAccount();
        user.setUsername(input.username().trim());
        user.setPasswordHash(encoder.encode(input.password()));
        user.setRole(input.role());
        user.setRealName(input.displayName().trim());
        user.setStatus(1);
        users.insert(user);
        return UserResponse.of(user);
    }

    @Override
    public UserResponse status(long id, UserStatusRequest input) {
        guard.requireRole(Role.ADMIN);
        if (id == StpUtil.getLoginIdAsLong()) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "不能修改自己的账号状态");
        }
        var user = users.selectById(id);
        if (user==null) throw new ResponseStatusException(HttpStatus.NOT_FOUND);
        var change = new UserAccount();
        change.setUserId(id);
        change.setStatus(input.enabled()?1:0);
        users.updateById(change);
        if (!input.enabled()) StpUtil.logout(id);
        user.setStatus(change.getStatus());
        return UserResponse.of(user);
    }
}
