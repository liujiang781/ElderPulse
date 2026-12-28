package cn.elderpulse.modules.notice.service;

import cn.elderpulse.common.PageQuery;
import cn.elderpulse.common.PageResult;
import cn.elderpulse.modules.notice.model.request.NoticeRequest;
import cn.elderpulse.modules.notice.model.response.NoticeEditedResponse;
import cn.elderpulse.modules.notice.model.response.NoticeCreatedResponse;
import cn.elderpulse.modules.notice.model.response.NoticeResponse;

public interface NoticeService {
    PageResult<NoticeResponse> list(PageQuery page);

    NoticeCreatedResponse publish(NoticeRequest body);

    NoticeEditedResponse edit(long id, NoticeRequest body);

    void withdraw(long id);
}
