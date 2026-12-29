package cn.elderpulse.modules.health.controller;

import cn.elderpulse.common.*;
import cn.elderpulse.modules.health.model.request.ReportCreateRequest;
import cn.elderpulse.modules.health.model.request.ReportDraftRequest;
import cn.elderpulse.modules.health.model.request.ReportSendRequest;
import cn.elderpulse.modules.health.model.response.ReportDraftResponse;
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

    @GetMapping("/drafts")
    ApiResult<PageResult<ReportDraftResponse>> drafts(@PathVariable long elder, @Valid PageQuery page) {
        return ApiResult.ok(service.drafts(elder, page));
    }

    @PostMapping("/drafts")
    ApiResult<ReportDraftResponse> createDraft(@PathVariable long elder, @RequestBody @Valid ReportDraftRequest body) {
        return ApiResult.ok(service.createDraft(elder, body));
    }

    @PutMapping("/drafts/{id}")
    ApiResult<ReportDraftResponse> editDraft(@PathVariable long elder, @PathVariable long id,
                                            @RequestBody @Valid ReportDraftRequest body) {
        return ApiResult.ok(service.editDraft(elder, id, body));
    }

    @PostMapping("/drafts/{id}/send")
    ApiResult<ReportSentResponse> sendDraft(@PathVariable long elder, @PathVariable long id,
                                          @RequestBody @Valid ReportSendRequest body) {
        return ApiResult.ok(service.sendDraft(elder, id, body.recipientId()));
    }

    @PostMapping
    public ApiResult<ReportSentResponse> send(@PathVariable long elder, @RequestBody @Valid ReportCreateRequest request) {
        return ApiResult.ok(service.send(elder, request));
    }

    @GetMapping
    ApiResult<PageResult<ReportResponse>> list(@PathVariable long elder, @Valid PageQuery page) {
        return ApiResult.ok(service.list(elder, page));
    }
}
