package cn.elderpulse.modules.chat.service;

import cn.elderpulse.common.PageQuery;
import cn.elderpulse.common.PageResult;
import cn.elderpulse.modules.chat.model.request.MessageSendRequest;
import cn.elderpulse.modules.chat.model.response.MessageSentResponse;
import cn.elderpulse.modules.chat.model.response.MessageResponse;
import cn.elderpulse.modules.chat.model.response.NotificationResponse;
import java.io.IOException;

public interface MessageService {
    MessageSentResponse send(long peer, long elderId, MessageSendRequest message) throws IOException;

    PageResult<MessageResponse> history(long peer, long elderId, PageQuery page);

    void markRead(java.util.List<Long> ids);
    PageResult<NotificationResponse> notifications(PageQuery page);
}
