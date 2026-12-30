package cn.elderpulse.modules.chat.service;

import cn.elderpulse.modules.chat.websocket.NotificationSocket;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import io.micrometer.core.instrument.MeterRegistry;
import java.util.UUID;
import lombok.extern.slf4j.Slf4j;
import org.slf4j.MDC;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Profile;
import org.springframework.data.redis.connection.Message;
import org.springframework.data.redis.connection.MessageListener;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.listener.ChannelTopic;
import org.springframework.data.redis.listener.RedisMessageListenerContainer;
import org.springframework.stereotype.Component;

@Component
@Profile("mysql & redis")
@Slf4j
public class RedisRelay implements MessageListener {
    record Hint(UUID origin, long user, NotificationSocket.Event type, UUID traceId) {}

    private final UUID origin = UUID.randomUUID();
    private final StringRedisTemplate redis;
    private final NotificationSocket socket;
    private final ObjectMapper json;
    private final MeterRegistry meters;
    private final String channel;

    RedisRelay(StringRedisTemplate redis, NotificationSocket socket, ObjectMapper json,
               MeterRegistry meters, @Value("${elderpulse.notification-channel}") String channel) {
        this.redis = redis;
        this.socket = socket;
        this.json = json;
        this.meters = meters;
        this.channel = channel;
    }

    @Bean
    RedisMessageListenerContainer notificationListener() {
        var container = new RedisMessageListenerContainer();
        container.setConnectionFactory(redis.getRequiredConnectionFactory());
        container.addMessageListener(this, new ChannelTopic(channel));
        container.setErrorHandler(error -> log.warn("通知订阅异常 {}", error.getClass().getSimpleName()));
        return container;
    }

    void publish(Inbox.Delivery delivery) {
        try {
            var hint = new Hint(origin, delivery.user(), delivery.type(), delivery.traceId());
            redis.convertAndSend(channel, json.writeValueAsString(hint));
            meters.counter("elderpulse.relay.published").increment();
        } catch (JsonProcessingException | org.springframework.dao.DataAccessException ex) {
            meters.counter("elderpulse.relay.failures").increment();
            log.warn("跨实例提示发送失败，站内通知已保存 {}", ex.getClass().getSimpleName());
        }
    }

    @Override
    public void onMessage(Message message, byte[] pattern) {
        try {
            var hint = json.readValue(message.getBody(), Hint.class);
            if (hint.origin() == null || hint.type() == null || hint.traceId() == null || hint.user() <= 0) {
                log.warn("忽略字段缺失的通知");
                return;
            }
            // 本机直接投递，订阅端只处理其他实例的提示。不要在此重新发布。
            if (origin.equals(hint.origin())) return;
            try (var ignored = MDC.putCloseable("traceId", hint.traceId().toString())) {
                meters.counter("elderpulse.relay.received").increment();
                log.info("收到跨实例通知 type={}", hint.type());
                socket.push(hint.user(), hint.type());
            }
        } catch (java.io.IOException ex) {
            log.warn("忽略无法解析的通知");
        }
    }
}
