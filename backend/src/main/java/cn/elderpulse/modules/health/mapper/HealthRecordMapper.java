package cn.elderpulse.modules.health.mapper;

import cn.elderpulse.modules.health.model.entity.HealthRecord;
import cn.elderpulse.modules.health.model.response.HealthRecordResponse;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.springframework.context.annotation.Profile;

@Mapper
@Profile("mysql")
public interface HealthRecordMapper extends BaseMapper<HealthRecord> {
    IPage<HealthRecordResponse> history(Page<?> page, @Param("elder") long elder);
}
