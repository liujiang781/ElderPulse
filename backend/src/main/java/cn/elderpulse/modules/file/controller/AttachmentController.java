package cn.elderpulse.modules.file.controller;

import cn.elderpulse.common.ApiResult;
import cn.elderpulse.security.AccessGuard;
import cn.elderpulse.modules.file.service.AttachmentStore;
import cn.elderpulse.modules.file.model.response.AttachmentResponse;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import jakarta.validation.constraints.Positive;
import java.io.IOException;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.http.*;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping("/api/attachments")
@RequiredArgsConstructor
@SecurityRequirement(name = "session")
class AttachmentController {
    private final AttachmentStore store;
    private final AccessGuard guard;

    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    ApiResult<AttachmentResponse> upload(@RequestParam @Positive long conversationId,
            @RequestParam @Positive long elderId, @RequestPart MultipartFile file) throws IOException {
        return ApiResult.ok(store.save(guard.requireConversation(conversationId, elderId), file));
    }

    @GetMapping("/{id}")
    ResponseEntity<byte[]> download(@PathVariable UUID id, @RequestParam @Positive long conversationId,
            @RequestParam @Positive long elderId) throws IOException {
        var content = store.read(guard.requireConversation(conversationId, elderId), id);
        return ResponseEntity.ok().cacheControl(CacheControl.noStore())
                .contentType(MediaType.parseMediaType(content.mediaType()))
                .header("X-Content-Type-Options", "nosniff")
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=" + id)
                .body(content.bytes());
    }
}
