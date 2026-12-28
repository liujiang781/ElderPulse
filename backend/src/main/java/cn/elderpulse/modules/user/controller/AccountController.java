package cn.elderpulse.modules.user.controller;

import cn.elderpulse.common.*;
import cn.elderpulse.modules.user.model.request.LoginRequest;
import cn.elderpulse.modules.user.model.request.UserCreateRequest;
import cn.elderpulse.modules.user.model.request.UserStatusRequest;
import cn.elderpulse.modules.user.model.response.LoginResponse;
import cn.elderpulse.modules.user.model.response.UserResponse;
import cn.elderpulse.modules.user.service.AccountService;
import cn.elderpulse.security.*;
import cn.elderpulse.security.Role;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Profile;
import org.springframework.web.bind.annotation.*;

@RestController
@Profile("mysql")
@RequestMapping("/api")
@RequiredArgsConstructor
@SecurityRequirement(name="session")
public class AccountController {
    private final AccountService service;

    @PostMapping("/auth/login")
    ApiResult<LoginResponse> login(@Valid @RequestBody LoginRequest input) {
        return ApiResult.ok(service.login(input));
    }

    @GetMapping("/auth/me")
    ApiResult<UserResponse> me() {
        return ApiResult.ok(service.me());
    }

    @PostMapping("/auth/logout")
    ApiResult<Void> logout() {
        service.logout();
        return ApiResult.ok(null);
    }

    @GetMapping("/users")
    ApiResult<PageResult<UserResponse>> list(@RequestParam(required=false) Role role, @Valid PageQuery query) {
        return ApiResult.ok(service.list(role, query));
    }

    @PostMapping("/users")
    ApiResult<UserResponse> create(@Valid @RequestBody UserCreateRequest input) {
        return ApiResult.ok(service.create(input));
    }

    @PatchMapping("/users/{id}/status")
    ApiResult<UserResponse> status(@PathVariable long id, @RequestBody @Valid UserStatusRequest input) {
        return ApiResult.ok(service.status(id, input));
    }
}
