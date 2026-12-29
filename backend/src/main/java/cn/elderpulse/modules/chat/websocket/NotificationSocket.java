package cn.elderpulse.modules.chat.websocket;

import cn.dev33.satoken.stp.StpUtil;
import java.io.IOException;
import java.time.Instant;
import java.util.Map;
import io.micrometer.core.instrument.MeterRegistry;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.web.socket.*;
import org.springframework.web.socket.handler.TextWebSocketHandler;

@Component
public class NotificationSocket extends TextWebSocketHandler {
    public enum Event { MESSAGE, REPORT, ALERT }
    private final Map<WebSocketSession, Instant> pending = new ConcurrentHashMap<>();
    private record Login(String user, String token) {}
    private final Map<WebSocketSession, Login> authenticated = new ConcurrentHashMap<>();
    private final Map<String, Set<WebSocketSession>> byUser = new ConcurrentHashMap<>();

    public NotificationSocket(MeterRegistry registry) {
        registry.gaugeMapSize("elderpulse.ws.connections", java.util.List.of(), authenticated);
        registry.gaugeMapSize("elderpulse.ws.pending", java.util.List.of(), pending);
    }

    @Override
    public void afterConnectionEstablished(WebSocketSession session) {
        session.setTextMessageSizeLimit(512);
        pending.put(session, Instant.now().plusSeconds(10));
    }

    @Override
    protected void handleTextMessage(WebSocketSession session, TextMessage message) throws IOException {
        // 浏览器原生 WebSocket 不能自定义 Authorization 头，首帧传令牌，避免令牌出现在 URL。
        synchronized (session) {
            Instant deadline = pending.remove(session);
            String token = message.getPayload();
            Object id = deadline == null || Instant.now().isAfter(deadline) ? null : StpUtil.getLoginIdByToken(token);
            if (id == null) {
                reject(session);
                return;
            }
            String user = id.toString();
            authenticated.put(session, new Login(user, token));
            byUser.compute(user, (key, sessions) -> {
                if (sessions == null) sessions = ConcurrentHashMap.newKeySet();
                sessions.add(session);
                return sessions;
            });
            send(session, "READY");
        }
    }

    // 只给服务端选定的收件账号发送刷新提示。敏感内容由页面重新通过受控 HTTP 接口获取。
    public void push(long userId, Event event) {
        String user = Long.toString(userId);
        for (var session : byUser.getOrDefault(user, Set.of())) {
            Login login = authenticated.get(session);
            if (login == null || !user.equals(login.user())) continue;
            if (valid(login)) send(session, event.name());
            else reject(session);
        }
    }

    private boolean valid(Login login) {
        Object id = StpUtil.getLoginIdByToken(login.token());
        return id != null && login.user().equals(id.toString());
    }

    @Scheduled(fixedDelay = 5000)
    public void expire() {
        pending.forEach((session, deadline) -> {
            if (Instant.now().isAfter(deadline)) reject(session);
        });
        authenticated.forEach((session, login) -> {
            if (!valid(login)) reject(session);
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
        synchronized (session) {
            pending.remove(session);
            Login login = authenticated.remove(session);
            if (login != null) {
                byUser.computeIfPresent(login.user(), (user, sessions) -> {
                    sessions.remove(session);
                    return sessions.isEmpty() ? null : sessions;
                });
            }
        }
    }
}
