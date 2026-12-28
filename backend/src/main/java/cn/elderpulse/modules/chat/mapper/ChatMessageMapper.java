package cn.elderpulse.modules.chat.mapper;

import cn.elderpulse.modules.chat.model.entity.ChatMessage;
import cn.elderpulse.modules.chat.model.response.MessageResponse;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.springframework.context.annotation.Profile;

@Mapper
@Profile("mysql")
public interface ChatMessageMapper extends BaseMapper<ChatMessage> {
    IPage<MessageResponse> history(Page<?> page, @Param("me") long me, @Param("peer") long peer,
                                   @Param("elder") long elder);
}
