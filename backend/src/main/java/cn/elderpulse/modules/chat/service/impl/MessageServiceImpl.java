package cn.elderpulse.modules.chat.service.impl;

import cn.dev33.satoken.stp.StpUtil;
import cn.elderpulse.common.*;
import cn.elderpulse.modules.chat.model.request.MessageSendRequest;
import cn.elderpulse.modules.chat.model.entity.ChatMessage;
import cn.elderpulse.modules.chat.enums.MessageType;
import cn.elderpulse.modules.chat.mapper.ChatMessageMapper;
import cn.elderpulse.modules.chat.mapper.NotificationMapper;
import cn.elderpulse.modules.chat.service.Inbox;
import cn.elderpulse.modules.chat.service.MessageService;
import cn.elderpulse.modules.chat.model.response.MessageSentResponse;
import cn.elderpulse.modules.chat.model.response.MessageResponse;
import cn.elderpulse.modules.chat.model.response.NotificationResponse;
import cn.elderpulse.modules.file.service.AttachmentStore;
import cn.elderpulse.security.AccessGuard;
import java.io.IOException;
import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Profile;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
@Profile("mysql")
@RequiredArgsConstructor
public class MessageServiceImpl implements MessageService {
    private final AccessGuard guard;
    private final ChatMessageMapper messages;
    private final AttachmentStore store;
    private final Inbox inbox;
    private final NotificationMapper notifications;

    @Transactional
    @Override
    public MessageSentResponse send(long peer, long elderId, MessageSendRequest message) throws IOException {
        var conversation = guard.requireConversation(peer, elderId);
        String text = null;
        String file = null;
        if (message.type()==MessageType.TEXT) {
            text=message.text();
            if (text==null || text.isBlank()) throw new ResponseStatusException(HttpStatus.BAD_REQUEST);
        } else {
            // 只接受由当前双方上传的附件 ID，客户端不能提供任意下载地址。
            if (message.attachmentId()==null) throw new ResponseStatusException(HttpStatus.BAD_REQUEST);
            var attachment=store.read(conversation, message.attachmentId());
            if (attachment.mediaType().startsWith("image/") != (message.type()==MessageType.IMAGE)) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "消息与附件类型不一致");
            }
            file=message.attachmentId().toString();
        }
        var row = new ChatMessage();
        row.setElderUserId(conversation.elderId());
        row.setSenderId(conversation.userId());
        row.setReceiverId(peer);
        row.setContentType(message.type().name());
        row.setContent(text);
        row.setAttachmentUrl(file);
        // insert 的返回值是影响行数，数据库生成的主键会回填到实体中。
        messages.insert(row);
        long id = row.getMessageId();
        inbox.notify(peer, "新消息", "MESSAGE", id);
        return new MessageSentResponse(Long.toString(id),
                messages.selectById(id).getCreatedAt());
    }

    @Override
    public PageResult<MessageResponse> history(long peer, long elderId, PageQuery page) {
        var conversation = guard.requireConversation(peer, elderId);
        return PageResult.from(messages.history(page.toPage(), conversation.userId(), peer, conversation.elderId()));
    }

    @Override
    public void markRead(java.util.List<Long> ids) {
        notifications.markRead(StpUtil.getLoginIdAsLong(), ids);
    }

    @Override
    public PageResult<NotificationResponse> notifications(PageQuery page) {
        // 摘要由查询按当前关系生成，WebSocket 仍只发送事件类型。
        return PageResult.from(notifications.inbox(page.toPage(), StpUtil.getLoginIdAsLong()));
    }
}
