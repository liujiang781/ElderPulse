package cn.elderpulse.modules.file.service;

import cn.elderpulse.modules.file.model.response.AttachmentResponse;
import cn.elderpulse.security.AccessGuard.Conversation;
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

    public AttachmentStore(@Value("${elderpulse.upload-dir}") Path root) {
        this.root = root.toAbsolutePath().normalize();
    }

    public AttachmentResponse save(Conversation conversation, MultipartFile file) throws IOException {
        if (file.getSize() > LIMIT) throw new ResponseStatusException(HttpStatus.PAYLOAD_TOO_LARGE);
        byte[] bytes = file.getBytes();
        String type = detect(bytes);
        // 不采用客户端文件名。会话目录和随机 ID 共同限定附件的访问范围。
        UUID id = UUID.randomUUID();
        Path dir = Files.createDirectories(conversationDir(conversation));
        Path temp = Files.createTempFile(dir, "upload-", ".part");
        try {
            Files.write(temp, bytes);
            Files.move(temp, dir.resolve(id.toString()));
        } finally {
            Files.deleteIfExists(temp);
        }
        return new AttachmentResponse(id, type, bytes.length);
    }

    public AttachmentContent read(Conversation conversation, UUID id) throws IOException {
        // 解绑后旧下载链接同样失效，不能只在上传时校验。
        Path path = conversationDir(conversation).resolve(id.toString());
        if (!Files.isRegularFile(path, LinkOption.NOFOLLOW_LINKS)) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND);
        }
        byte[] bytes = Files.readAllBytes(path);
        return new AttachmentContent(detect(bytes), bytes);
    }

    // 同一对账号可能讨论多位老人。附件按老人、双方账号分别隔离。
    private Path conversationDir(Conversation conversation) {
        long self = conversation.userId();
        long peer = conversation.peer();
        return root.resolve(Long.toString(conversation.elderId()))
                .resolve(Math.min(self, peer) + "-" + Math.max(self, peer));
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
