package cn.elderpulse.modules.notice.service.impl;

import cn.dev33.satoken.stp.StpUtil;
import cn.elderpulse.common.*;
import cn.elderpulse.modules.notice.model.request.NoticeRequest;
import cn.elderpulse.modules.notice.model.entity.Announcement;
import cn.elderpulse.modules.notice.mapper.AnnouncementMapper;
import cn.elderpulse.modules.notice.service.NoticeService;
import cn.elderpulse.modules.notice.model.response.NoticeEditedResponse;
import cn.elderpulse.modules.notice.model.response.NoticeCreatedResponse;
import cn.elderpulse.modules.notice.model.response.NoticeResponse;
import cn.elderpulse.security.*;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Profile;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

@Service
@Profile("mysql")
@RequiredArgsConstructor
public class NoticeServiceImpl implements NoticeService {
    private final AnnouncementMapper notices;

    private final AccessGuard guard;

    @Override
    public PageResult<NoticeResponse> list(PageQuery page) {
        return PageResult.from(notices.published(page.toPage()));
    }

    @Override
    public NoticeCreatedResponse publish(NoticeRequest body) {
        guard.requireRole(Role.ADMIN);
        var row = new Announcement();
        row.setTitle(body.title());
        row.setContent(body.content());
        row.setPublisherId(StpUtil.getLoginIdAsLong());
        notices.insert(row);
        return new NoticeCreatedResponse(row.getAnnouncementId().toString());
    }

    @Override
    public NoticeEditedResponse edit(long id, NoticeRequest body) {
        guard.requireRole(Role.ADMIN);
        int changed = notices.update(null, Wrappers.<Announcement>lambdaUpdate()
                .eq(Announcement::getAnnouncementId, id).eq(Announcement::getStatus, "PUBLISHED")
                .set(Announcement::getTitle, body.title()).set(Announcement::getContent, body.content()));
        if (changed == 0) throw new ResponseStatusException(HttpStatus.NOT_FOUND);
        return new NoticeEditedResponse(body.title(), body.content());
    }

    @Override
    public void withdraw(long id) {
        guard.requireRole(Role.ADMIN);
        if (notices.update(null, Wrappers.<Announcement>lambdaUpdate()
                .eq(Announcement::getAnnouncementId, id).set(Announcement::getStatus, "WITHDRAWN")) == 0)
            throw new ResponseStatusException(HttpStatus.NOT_FOUND);
    }
}
