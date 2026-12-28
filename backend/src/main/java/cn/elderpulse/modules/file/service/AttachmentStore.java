package cn.elderpulse.modules.file.service;

import cn.elderpulse.modules.file.model.response.AttachmentResponse;
import cn.elderpulse.security.AccessGuard;
import java.io.IOException;
import java.nio.file.*;
import java.util.UUID;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

@Service
public class AttachmentStore {
    private static final int LIMIT = 5 * 1024 * 1024;
    private final Path root;
    private final AccessGuard guard;

    public AttachmentStore(@Value("${elderpulse.upload-dir}") Path root, AccessGuard guard) {
        this.root = root.toAbsolutePath().normalize();
        this.guard = guard;
    }

    public AttachmentResponse save(long conversationId, MultipartFile file) throws IOException {
        Path dir = Files.createDirectories(conversationDir(conversationId));
        if (file.getSize() > LIMIT) throw new ResponseStatusException(HttpStatus.PAYLOAD_TOO_LARGE);
        byte[] bytes = file.getBytes();
        String type = detect(bytes);
        // 不采用客户端文件名。会话目录和随机 ID 共同限定附件的访问范围。
        UUID id = UUID.randomUUID();
        Files.write(dir.resolve(id.toString()), bytes, StandardOpenOption.CREATE_NEW);
        return new AttachmentResponse(id, type, bytes.length);
    }

    public AttachmentContent read(long conversationId, UUID id) throws IOException {
        // 解绑后旧下载链接同样失效，不能只在上传时校验。
        Path path = conversationDir(conversationId).resolve(id.toString());
        if (!Files.isRegularFile(path, LinkOption.NOFOLLOW_LINKS)) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND);
        }
        byte[] bytes = Files.readAllBytes(path);
        return new AttachmentContent(detect(bytes), bytes);
    }

    // 双方看到的对方 ID 不同，用排序后的账号对定位同一目录，并隔离其他联系人。
    private Path conversationDir(long peer) {
        long self = guard.requireConversation(peer);
        return root.resolve(Math.min(self, peer) + "-" + Math.max(self, peer));
    }

    // 文件头只用于筛选允许的容器格式，不依赖浏览器声明的 MIME 类型。
    private static String detect(byte[] bytes) {
        if (starts(bytes, 0x89, 0x50, 0x4e, 0x47, 13, 10, 26, 10)) return "image/png";
        if (starts(bytes, 0xff, 0xd8, 0xff)) return "image/jpeg";
        if (starts(bytes, 'O', 'g', 'g', 'S')) return "audio/ogg";
        if (starts(bytes, 0x1a, 0x45, 0xdf, 0xa3)) return "audio/webm";
        throw new ResponseStatusException(HttpStatus.UNSUPPORTED_MEDIA_TYPE, "仅接收 PNG、JPEG、OGG 或 WebM");
    }

    private static boolean starts(byte[] bytes, int... header) {
        if (bytes.length <= header.length) return false;
        for (int i = 0; i < header.length; i++) {
            if (Byte.toUnsignedInt(bytes[i]) != header[i]) return false;
        }
        return true;
    }
}
