package cn.elderpulse.modules.chat.mapper;

import cn.elderpulse.modules.chat.model.entity.Notification;
import cn.elderpulse.modules.chat.model.response.NotificationResponse;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.springframework.context.annotation.Profile;

@Mapper
@Profile("mysql")
public interface NotificationMapper extends BaseMapper<Notification> {
    int markRead(@Param("user") long user, @Param("ids") java.util.List<Long> ids);
    IPage<NotificationResponse> inbox(Page<?> page, @Param("user") long user);
}
