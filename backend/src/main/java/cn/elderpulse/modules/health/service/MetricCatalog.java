package cn.elderpulse.modules.health.service;

import cn.elderpulse.modules.health.mapper.MetricDictMapper;
import cn.elderpulse.modules.health.model.entity.MetricDict;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import lombok.RequiredArgsConstructor;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.context.annotation.Profile;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

@Service
@Profile("mysql")
@RequiredArgsConstructor
public class MetricCatalog {
    private final MetricDictMapper metrics;

    // 只缓存标准编码对应的公共字典。写入校验始终使用最新的启用状态、单位及取值范围。
    @Cacheable(cacheNames = "metrics", condition = "#p0 != null && #p0.matches('[A-Z_]{1,32}')")
    public MetricDict forStats(String code) {
        return active(code);
    }

    public MetricDict active(String code) {
        var definition = metrics.selectOne(Wrappers.<MetricDict>lambdaQuery()
                .eq(MetricDict::getMetricCode, code).eq(MetricDict::getStatus, 1));
        if (definition == null) throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "指标不存在或已停用");
        return definition;
    }
}
