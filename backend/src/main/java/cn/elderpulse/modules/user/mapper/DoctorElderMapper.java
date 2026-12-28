package cn.elderpulse.modules.user.mapper;

import cn.elderpulse.modules.user.model.entity.DoctorElder;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import java.util.List;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.springframework.context.annotation.Profile;

@Mapper
@Profile("mysql")
public interface DoctorElderMapper extends BaseMapper<DoctorElder> {
    List<Long> activeDoctors(@Param("elder") long elder);
}
