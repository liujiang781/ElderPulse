package cn.elderpulse.modules.user.mapper;

import cn.elderpulse.modules.user.model.entity.FamilyBinding;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Mapper;
import org.springframework.context.annotation.Profile;

@Mapper
@Profile("mysql")
public interface FamilyBindingMapper extends BaseMapper<FamilyBinding> {}
