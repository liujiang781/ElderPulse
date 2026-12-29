package cn.elderpulse.modules.health.controller;

import cn.elderpulse.common.*;
import cn.elderpulse.modules.health.model.request.ArchiveRequest;
import cn.elderpulse.modules.health.model.request.HealthRecordCreateRequest;
import cn.elderpulse.modules.health.model.request.ThresholdRequest;
import cn.elderpulse.modules.health.model.response.ThresholdResponse;
import cn.elderpulse.modules.health.model.response.ArchiveResponse;
import cn.elderpulse.modules.health.model.response.AlertResponse;
import cn.elderpulse.modules.health.model.response.HealthRecordResponse;
import cn.elderpulse.modules.health.model.response.HealthStatsResponse;
import cn.elderpulse.modules.health.model.response.RecordSavedResponse;
import cn.elderpulse.modules.health.service.HealthService;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import jakarta.validation.Valid;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Profile;
import org.springframework.web.bind.annotation.*;

@RestController
@Profile("mysql")
@RequestMapping("/api/elders/{elder}")
@RequiredArgsConstructor
@SecurityRequirement(name="session")
public class HealthController {
    private final HealthService service;

    @GetMapping("/archive")
    ApiResult<ArchiveResponse> archive(@PathVariable long elder) {
        return ApiResult.ok(service.archive(elder));
    }

    @PutMapping("/archive")
    ApiResult<ArchiveResponse> archive(@PathVariable long elder, @RequestBody @Valid ArchiveRequest body) {
        return ApiResult.ok(service.saveArchive(elder, body));
    }

    @PostMapping("/records")
    ApiResult<RecordSavedResponse> record(@PathVariable long elder, @RequestBody @Valid HealthRecordCreateRequest body) {
        return ApiResult.ok(service.record(elder, body));
    }

    @GetMapping("/records")
    ApiResult<PageResult<HealthRecordResponse>> records(@PathVariable long elder, @Valid PageQuery page) {
        return ApiResult.ok(service.history(elder, page));
    }

    @PutMapping("/thresholds/{metric}")
    ApiResult<ThresholdResponse> configure(@PathVariable long elder, @PathVariable String metric, @RequestBody @Valid ThresholdRequest limits) {
        return ApiResult.ok(service.configure(elder, metric, limits));
    }

    @GetMapping("/alerts")
    ApiResult<PageResult<AlertResponse>> alerts(@PathVariable long elder, @Valid PageQuery page) {
        return ApiResult.ok(service.alerts(elder, page));
    }

    @PatchMapping("/alerts/{alert}/handle")
    ApiResult<Map<String, String>> handle(@PathVariable long elder, @PathVariable long alert) {
        service.handle(elder, alert);
        return ApiResult.ok(Map.of("status", "HANDLED"));
    }

    @GetMapping("/stats")
    ApiResult<HealthStatsResponse> stats(@PathVariable long elder, @RequestParam String metric,
                       @RequestParam String start, @RequestParam String end) {
        return ApiResult.ok(service.stats(elder, metric, start, end));
    }
}
