package cn.elderpulse.modules.user.service;

import cn.elderpulse.common.PageQuery;
import cn.elderpulse.common.PageResult;
import cn.elderpulse.modules.user.model.request.LoginRequest;
import cn.elderpulse.modules.user.model.request.UserCreateRequest;
import cn.elderpulse.modules.user.model.request.UserStatusRequest;
import cn.elderpulse.modules.user.model.response.LoginResponse;
import cn.elderpulse.modules.user.model.response.UserResponse;
import cn.elderpulse.security.Role;

public interface AccountService {
    LoginResponse login(LoginRequest input);

    UserResponse me();

    void logout();

    PageResult<UserResponse> list(Role role, PageQuery query);

    UserResponse create(UserCreateRequest input);

    UserResponse status(long id, UserStatusRequest input);
}
