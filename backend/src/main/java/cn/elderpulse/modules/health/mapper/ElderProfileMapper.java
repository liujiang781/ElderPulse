package cn.elderpulse.modules.health.mapper;

import cn.elderpulse.modules.health.model.entity.ElderProfile;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Mapper;
import org.springframework.context.annotation.Profile;

@Mapper
@Profile("mysql")
public interface ElderProfileMapper extends BaseMapper<ElderProfile> {
    int upsert(ElderProfile row);
}
