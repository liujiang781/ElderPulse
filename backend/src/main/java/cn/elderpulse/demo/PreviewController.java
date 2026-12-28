package cn.elderpulse.demo;

import cn.elderpulse.common.ApiResult;
import cn.elderpulse.modules.health.domain.HealthRules;
import cn.elderpulse.modules.health.domain.Measurement;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import java.time.Duration;
import java.util.List;
import org.springframework.context.annotation.Profile;
import org.springframework.web.bind.annotation.*;

@Profile("demo")
@RestController
class PreviewController {
    record Input(@Valid @NotNull Measurement current,
                 @NotNull @Size(max = 100) List<@Valid @NotNull Measurement> recent,
                 @Valid HealthRules.Range personal, @Valid HealthRules.Range fallback) {}
    record Preview(String unit, HealthRules.Alert alert, HealthRules.Match match) {}

    // 这里只计算传入的虚构数据。真实录入时，来源、阈值和历史数据必须由服务端确定。
    @PostMapping("/api/demo/preview")
    ApiResult<Preview> preview(@Valid @RequestBody Input input) {
        var current = input.current();
        return ApiResult.ok(new Preview(current.metric().unit,
                HealthRules.evaluate(current.value(), input.personal(), input.fallback()),
                HealthRules.compare(current, input.recent(), Duration.ofMinutes(1))));
    }
}
