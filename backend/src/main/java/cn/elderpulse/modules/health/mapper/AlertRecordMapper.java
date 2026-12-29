package cn.elderpulse.modules.health.mapper;

import cn.elderpulse.modules.health.model.entity.AlertRecord;
import cn.elderpulse.modules.health.model.response.AlertResponse;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.springframework.context.annotation.Profile;

@Mapper
@Profile("mysql")
public interface AlertRecordMapper extends BaseMapper<AlertRecord> {
    IPage<AlertResponse> alerts(Page<?> page, @Param("elder") long elder);
}
