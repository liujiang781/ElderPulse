package cn.elderpulse.demo;

import cn.elderpulse.common.ApiResult;
import java.util.List;
import org.springframework.context.annotation.Profile;
import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@Profile("demo")
@RestController
@CrossOrigin(origins = {"http://localhost:5173", "http://127.0.0.1:5173"})
class DemoController {
    record Sample(String source, String measuredAt, int heartRate) {}

    @GetMapping("/api/demo/records")
    ApiResult<List<Sample>> samples() {
        return ApiResult.ok(List.of(
            new Sample("ELDER", "2026-01-01T08:00:00+08:00", 72),
            new Sample("FAMILY", "2026-01-02T08:00:00+08:00", 81),
            new Sample("DOCTOR", "2026-01-03T08:00:00+08:00", 75)
        ));
    }
}
