package cn.elderpulse.config;

import cn.elderpulse.modules.chat.websocket.NotificationSocket;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.web.socket.config.annotation.*;

@Configuration
@EnableScheduling
@EnableWebSocket
public class SocketConfig implements WebSocketConfigurer {
    private final NotificationSocket socket;
    private final String[] origins;

    public SocketConfig(NotificationSocket socket, @Value("${elderpulse.origins}") String[] origins) {
        this.socket = socket;
        this.origins = origins;
    }

    @Override
    public void registerWebSocketHandlers(WebSocketHandlerRegistry registry) {
        registry.addHandler(socket, "/ws/notifications").setAllowedOrigins(origins);
    }
}
