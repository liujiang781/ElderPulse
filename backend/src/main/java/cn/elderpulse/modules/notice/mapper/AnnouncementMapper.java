package cn.elderpulse.modules.notice.mapper;

import cn.elderpulse.modules.notice.model.entity.Announcement;
import cn.elderpulse.modules.notice.model.response.NoticeResponse;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import org.apache.ibatis.annotations.Mapper;
import org.springframework.context.annotation.Profile;

@Mapper
@Profile("mysql")
public interface AnnouncementMapper extends BaseMapper<Announcement> {
    IPage<NoticeResponse> published(Page<?> page);
}
