package cn.elderpulse.modules.chat.controller;

import cn.elderpulse.common.*;
import cn.elderpulse.modules.chat.model.request.MessageSendRequest;
import cn.elderpulse.modules.chat.model.response.MessageSentResponse;
import cn.elderpulse.modules.chat.model.response.MessageResponse;
import cn.elderpulse.modules.chat.model.response.NotificationResponse;
import cn.elderpulse.modules.chat.service.MessageService;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import java.util.List;
import java.util.Map;
import java.io.IOException;
import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Profile;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api")
@Profile("mysql")
@RequiredArgsConstructor
@SecurityRequirement(name="session")
public class MessageController {
    private final MessageService service;

    @PostMapping("/conversations/{peer}/messages")
    public ApiResult<MessageSentResponse> send(@PathVariable long peer, @RequestParam long elderId,
            @RequestBody @Valid MessageSendRequest message) throws IOException {
        return ApiResult.ok(service.send(peer, elderId, message));
    }

    @GetMapping("/conversations/{peer}/messages")
    ApiResult<PageResult<MessageResponse>> history(@PathVariable long peer,
            @RequestParam long elderId, @Valid PageQuery page) {
        return ApiResult.ok(service.history(peer, elderId, page));
    }

    public record ReadRequest(@NotNull @Size(min = 1, max = 500) List<@NotNull @Positive Long> ids) {}

    @PatchMapping("/notifications/read")
    ApiResult<Map<String, String>> markRead(@Valid @RequestBody ReadRequest input) {
        service.markRead(input.ids());
        return ApiResult.ok(Map.of("status", "READ"));
    }

    @GetMapping("/notifications")
    ApiResult<PageResult<NotificationResponse>> notifications(@Valid PageQuery page) {
        return ApiResult.ok(service.notifications(page));
    }
}
