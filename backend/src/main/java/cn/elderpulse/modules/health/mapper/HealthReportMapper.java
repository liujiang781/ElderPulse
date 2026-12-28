package cn.elderpulse.modules.health.mapper;

import cn.elderpulse.modules.health.model.entity.HealthReport;
import cn.elderpulse.modules.health.model.response.ReportResponse;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.springframework.context.annotation.Profile;

@Mapper
@Profile("mysql")
public interface HealthReportMapper extends BaseMapper<HealthReport> {
    IPage<ReportResponse> visible(Page<?> page, @Param("elder") long elder, @Param("user") long user,
            @Param("doctor") boolean doctor);
}
