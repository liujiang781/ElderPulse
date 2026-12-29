package cn.elderpulse.modules.chat.websocket;

import cn.dev33.satoken.stp.StpUtil;
import java.io.IOException;
import java.time.Instant;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.web.socket.*;
import org.springframework.web.socket.handler.TextWebSocketHandler;

@Component
public class NotificationSocket extends TextWebSocketHandler {
    public enum Event { MESSAGE, REPORT, ALERT }
    private final Map<WebSocketSession, Instant> pending = new ConcurrentHashMap<>();
    private final Map<WebSocketSession, String> authenticated = new ConcurrentHashMap<>();

    @Override
    public void afterConnectionEstablished(WebSocketSession session) {
        session.setTextMessageSizeLimit(512);
        pending.put(session, Instant.now().plusSeconds(10));
    }

    @Override
    protected void handleTextMessage(WebSocketSession session, TextMessage message) throws IOException {
        // 浏览器原生 WebSocket 不能自定义 Authorization 头，首帧传令牌，避免令牌出现在 URL。
        Instant deadline = pending.remove(session);
        String token = message.getPayload();
        if (deadline == null || Instant.now().isAfter(deadline) || StpUtil.getLoginIdByToken(token) == null) {
            reject(session);
            return;
        }
        authenticated.put(session, token);
        send(session, "READY");
    }

    // 只给服务端选定的收件账号发送刷新提示。敏感内容由页面重新通过受控 HTTP 接口获取。
    public void push(long userId, Event event) {
        authenticated.forEach((session, token) -> {
            Object id = StpUtil.getLoginIdByToken(token);
            if (id == null) reject(session);
            else if (Long.toString(userId).equals(id.toString())) send(session, event.name());
        });
    }

    @Scheduled(fixedDelay = 5000)
    public void expire() {
        pending.forEach((session, deadline) -> {
            if (Instant.now().isAfter(deadline)) reject(session);
        });
        authenticated.forEach((session, token) -> {
            if (StpUtil.getLoginIdByToken(token) == null) reject(session);
        });
    }

    private void send(WebSocketSession session, String text) {
        try {
            synchronized (session) {
                session.sendMessage(new TextMessage(text));
            }
        } catch (IOException | IllegalStateException ex) {
            reject(session);
        }
    }

    private void reject(WebSocketSession session) {
        afterConnectionClosed(session, CloseStatus.POLICY_VIOLATION);
        try {
            session.close(CloseStatus.POLICY_VIOLATION);
        } catch (IOException ignored) {
            // 连接已断开，映射已清理。
        }
    }

    @Override
    public void afterConnectionClosed(WebSocketSession session, CloseStatus status) {
        pending.remove(session);
        authenticated.remove(session);
    }
}
