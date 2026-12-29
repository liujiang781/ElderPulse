package cn.elderpulse.modules.chat.service;

import cn.elderpulse.modules.chat.model.entity.Notification;
import cn.elderpulse.modules.chat.mapper.NotificationMapper;
import cn.elderpulse.modules.chat.websocket.NotificationSocket;
import lombok.RequiredArgsConstructor;
import java.util.Optional;
import java.util.UUID;
import org.slf4j.MDC;
import io.micrometer.core.instrument.MeterRegistry;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Service;
import org.springframework.transaction.event.TransactionalEventListener;

@Service
@Profile("mysql")
@RequiredArgsConstructor
public class Inbox {
    private final NotificationMapper notifications;
    private final ApplicationEventPublisher events;
    private final NotificationSocket socket;
    private final Optional<RedisRelay> relay;
    private final MeterRegistry meters;
    record Delivery(long user, NotificationSocket.Event type, UUID traceId) {}

    public void notify(long user, String title, String type, long id) {
        var row = new Notification();
        row.setUserId(user);
        row.setTitle(title);
        row.setBizType(type);
        row.setBizId(id);
        notifications.insert(row);
        String trace = MDC.get("traceId");
        events.publishEvent(new Delivery(user, NotificationSocket.Event.valueOf(type),
                trace == null ? UUID.randomUUID() : UUID.fromString(trace)));
    }

    // 事务提交后客户端才查得到新数据，回滚时不会推送虚假提醒。
    @TransactionalEventListener
    public void deliver(Delivery delivery) {
        meters.counter("elderpulse.notifications.committed", "type", delivery.type().name()).increment();
        relay.ifPresent(bus -> bus.publish(delivery));
        socket.push(delivery.user(), delivery.type());
    }
}
