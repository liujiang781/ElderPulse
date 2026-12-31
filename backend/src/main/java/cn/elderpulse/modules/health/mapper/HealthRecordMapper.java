package cn.elderpulse.modules.health.mapper;

import cn.elderpulse.modules.health.model.entity.HealthRecord;
import cn.elderpulse.modules.health.domain.RecordContext;
import java.time.LocalDateTime;
import java.math.BigDecimal;
import java.util.List;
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
    int voidRecord(@Param("elder") long elder, @Param("id") long id,
                   @Param("actor") long actor, @Param("reason") String reason);

    record Summary(String code, String unit, long samples, BigDecimal total, long abnormal, long unassessed) {}

    List<Summary> summarize(@Param("elder") long elder, @Param("metric") String metric,
                            @Param("start") LocalDateTime start, @Param("end") LocalDateTime end);

    RecordContext recordContext(@Param("actor") long actor, @Param("elder") long elder, @Param("code") String code,
                                @Param("start") LocalDateTime start, @Param("end") LocalDateTime end);
    IPage<HealthRecordResponse> history(Page<?> page, @Param("elder") long elder);
}
