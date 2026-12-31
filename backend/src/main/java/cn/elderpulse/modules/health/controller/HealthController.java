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
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import java.util.Map;
import java.util.concurrent.Semaphore;
import java.util.stream.IntStream;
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

    // 在事务申请连接前排队。每组允许一个写入和一个交接中的请求，避免热点耗尽连接池。
    // 分组碰撞只影响排队；跨实例互斥和去重仍由 MySQL 行锁保证。
    private final Semaphore[] writers = IntStream.range(0, 1024)
            .mapToObj(i -> new Semaphore(2, true)).toArray(Semaphore[]::new);

    @GetMapping("/archive")
    ApiResult<ArchiveResponse> archive(@PathVariable long elder) {
        return ApiResult.ok(service.archive(elder));
    }

    @PutMapping("/archive")
    ApiResult<ArchiveResponse> archive(@PathVariable long elder, @RequestBody @Valid ArchiveRequest body) {
        return ApiResult.ok(service.saveArchive(elder, body));
    }

    @PostMapping("/records")
    ApiResult<RecordSavedResponse> record(@PathVariable long elder, @RequestBody @Valid HealthRecordCreateRequest body)
            throws InterruptedException {
        var slot = writers[Math.floorMod(Long.hashCode(elder), writers.length)];
        slot.acquire();
        try {
            return ApiResult.ok(service.record(elder, body));
        } finally {
            slot.release();
        }
    }

    public record VoidRequest(@NotBlank @Size(max = 200) String reason) {}

    @PatchMapping("/records/{id}/void")
    ApiResult<Map<String, String>> voidRecord(@PathVariable long elder, @PathVariable long id,
                                             @RequestBody @Valid VoidRequest input) {
        service.voidRecord(elder, id, input.reason());
        return ApiResult.ok(Map.of("status", "VOIDED"));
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
