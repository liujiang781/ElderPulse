package cn.elderpulse.modules.user.mapper;

import cn.elderpulse.modules.user.model.entity.UserAccount;
import cn.elderpulse.modules.user.model.response.ElderResponse;
import cn.elderpulse.modules.user.model.response.RelationResponse;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import java.util.List;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.springframework.context.annotation.Profile;

@Mapper
@Profile("mysql")
public interface UserMapper extends BaseMapper<UserAccount> {
    List<ElderResponse> elders(@Param("user") long user);

    List<RelationResponse> relations(@Param("elder") long elder);

    Long lockElder(@Param("elder") long elder);

    boolean boundFamily(@Param("user") long user, @Param("elder") long elder);

    boolean assignedDoctor(@Param("user") long user, @Param("elder") long elder);

    boolean sharedElder(@Param("doctor") long doctor, @Param("family") long family);
}
