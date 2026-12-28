package cn.elderpulse.modules.user.controller;

import cn.elderpulse.common.ApiResult;
import cn.elderpulse.modules.user.model.request.RelationBindRequest;
import cn.elderpulse.modules.user.model.response.BindingResponse;
import cn.elderpulse.modules.user.model.response.ElderResponse;
import cn.elderpulse.modules.user.model.response.RelationStatusResponse;
import cn.elderpulse.modules.user.model.response.RelationResponse;
import cn.elderpulse.modules.user.service.RelationService;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import jakarta.validation.Valid;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Profile;
import org.springframework.web.bind.annotation.*;

@RestController
@Profile("mysql")
@RequestMapping("/api/elders")
@RequiredArgsConstructor
@SecurityRequirement(name="session")
public class RelationController {
    private final RelationService service;

    @GetMapping
    ApiResult<List<ElderResponse>> elders() {
        return ApiResult.ok(service.elders());
    }

    @GetMapping("/{elder}/relations")
    ApiResult<List<RelationResponse>> relations(@PathVariable long elder) {
        return ApiResult.ok(service.relations(elder));
    }

    @PostMapping("/{elder}/relations")
    public ApiResult<BindingResponse> bind(@PathVariable long elder, @Valid @RequestBody RelationBindRequest input) {
        return ApiResult.ok(service.bind(elder, input));
    }

    @DeleteMapping("/{elder}/relations/{relation}")
    ApiResult<RelationStatusResponse> unbind(@PathVariable long elder, @PathVariable String relation) {
        return ApiResult.ok(service.unbind(elder, relation));
    }
}
