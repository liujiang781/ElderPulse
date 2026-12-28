package cn.elderpulse.modules.health.mapper;

import cn.elderpulse.modules.health.model.entity.MetricDict;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Mapper;
import org.springframework.context.annotation.Profile;

@Mapper
@Profile("mysql")
public interface MetricDictMapper extends BaseMapper<MetricDict> {}
