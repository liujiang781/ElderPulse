package cn.elderpulse.modules.notice.controller;

import cn.elderpulse.common.*;
import cn.elderpulse.modules.notice.model.request.NoticeRequest;
import cn.elderpulse.modules.notice.model.response.NoticeEditedResponse;
import cn.elderpulse.modules.notice.model.response.NoticeCreatedResponse;
import cn.elderpulse.modules.notice.model.response.NoticeResponse;
import cn.elderpulse.modules.notice.service.NoticeService;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Profile;
import org.springframework.web.bind.annotation.*;

@RestController
@Profile("mysql")
@RequestMapping("/api/notices")
@RequiredArgsConstructor
@SecurityRequirement(name="session")
class NoticeController {
    private final NoticeService service;

    @GetMapping
    ApiResult<PageResult<NoticeResponse>> list(@Valid PageQuery page) {
        return ApiResult.ok(service.list(page));
    }

    @PostMapping
    ApiResult<NoticeCreatedResponse> publish(@RequestBody @Valid NoticeRequest body) {
        return ApiResult.ok(service.publish(body));
    }

    @PutMapping("/{id}")
    ApiResult<NoticeEditedResponse> edit(@PathVariable long id, @RequestBody @Valid NoticeRequest body) {
        return ApiResult.ok(service.edit(id, body));
    }

    @DeleteMapping("/{id}")
    ApiResult<Void> withdraw(@PathVariable long id) {
        service.withdraw(id);
        return ApiResult.ok(null);
    }
}
