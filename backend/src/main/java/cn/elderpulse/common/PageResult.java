package cn.elderpulse.common;

import com.baomidou.mybatisplus.core.metadata.IPage;
import java.util.List;

public record PageResult<T>(List<T> items, long total) {
    public static <T> PageResult<T> from(IPage<T> result) {
        return new PageResult<>(result.getRecords(), result.getTotal());
    }
}
