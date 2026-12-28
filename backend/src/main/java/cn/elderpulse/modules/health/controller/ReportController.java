package cn.elderpulse.modules.health.controller;

import cn.elderpulse.common.*;
import cn.elderpulse.modules.health.model.request.ReportCreateRequest;
import cn.elderpulse.modules.health.model.response.ReportSentResponse;
import cn.elderpulse.modules.health.model.response.ReportResponse;
import cn.elderpulse.modules.health.service.ReportService;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Profile;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/elders/{elder}/reports")
@Profile("mysql")
@RequiredArgsConstructor
@SecurityRequirement(name="session")
public class ReportController {
    private final ReportService service;

    @PostMapping
    public ApiResult<ReportSentResponse> send(@PathVariable long elder, @RequestBody @Valid ReportCreateRequest request) {
        return ApiResult.ok(service.send(elder, request));
    }

    @GetMapping
    ApiResult<PageResult<ReportResponse>> list(@PathVariable long elder, @Valid PageQuery page) {
        return ApiResult.ok(service.list(elder, page));
    }
}
