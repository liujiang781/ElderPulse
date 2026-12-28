package cn.elderpulse.modules.chat.service;

import cn.elderpulse.common.PageQuery;
import cn.elderpulse.common.PageResult;
import cn.elderpulse.modules.chat.model.request.MessageSendRequest;
import cn.elderpulse.modules.chat.model.response.MessageSentResponse;
import cn.elderpulse.modules.chat.model.response.MessageResponse;
import cn.elderpulse.modules.chat.model.response.NotificationResponse;
import java.io.IOException;

public interface MessageService {
    MessageSentResponse send(long peer, MessageSendRequest message) throws IOException;

    PageResult<MessageResponse> history(long peer, PageQuery page);

    PageResult<NotificationResponse> notifications(PageQuery page);
}
