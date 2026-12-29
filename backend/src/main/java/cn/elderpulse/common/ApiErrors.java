package cn.elderpulse.common;

import cn.dev33.satoken.exception.NotLoginException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.server.ResponseStatusException;
import lombok.extern.slf4j.Slf4j;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatusCode;
import org.springframework.lang.Nullable;
import org.springframework.web.context.request.WebRequest;

@RestControllerAdvice
@Slf4j
class ApiErrors extends ResponseEntityExceptionHandler {
    @ExceptionHandler({org.springframework.data.redis.RedisConnectionFailureException.class,
            org.springframework.data.redis.RedisSystemException.class})
    ResponseEntity<ApiResult<Void>> redisUnavailable(Exception ex) {
        log.warn("Redis 服务异常 {}", ex.getClass().getSimpleName());
        return ResponseEntity.status(503).body(new ApiResult<>(503, "服务暂时不可用，请稍后重试", null));
    }

    @ExceptionHandler(org.springframework.dao.DuplicateKeyException.class)
    ResponseEntity<ApiResult<Void>> duplicate() {
        return ResponseEntity.status(409).body(new ApiResult<>(409, "记录已存在", null));
    }

    @ExceptionHandler(NotLoginException.class)
    ResponseEntity<ApiResult<Void>> loginRequired() {
        return ResponseEntity.status(401).body(new ApiResult<>(401, "请先登录或重新登录", null));
    }

    @ExceptionHandler(Exception.class)
    ResponseEntity<ApiResult<Void>> unexpected(Exception ex) {
        // 不把堆栈、文件路径和请求参数回传给浏览器。
        log.error("请求异常类型 {}", ex.getClass().getName());
        return ResponseEntity.internalServerError().body(new ApiResult<>(500, "服务暂时不可用", null));
    }

    @Override
    protected ResponseEntity<Object> handleExceptionInternal(
            Exception ex, @Nullable Object body, HttpHeaders headers,
            HttpStatusCode status, WebRequest request) {
        String message = switch (status.value()) {
            case 400 -> "参数格式或取值不正确";
            case 403 -> "无权访问";
            case 404 -> "资源不存在";
            case 405 -> "请求方法不支持";
            case 413 -> "附件超过大小限制";
            case 415 -> "不支持的文件或请求类型";
            default -> "请求失败";
        };
        if (ex instanceof MethodArgumentNotValidException validation
                && validation.getFieldError() != null) {
            message = "请检查字段 " + validation.getFieldError().getField();
        } else if (ex instanceof ResponseStatusException error && status.is4xxClientError()
                && error.getClass() == ResponseStatusException.class && error.getReason() != null) {
            message = error.getReason();
        }
        return new ResponseEntity<>(new ApiResult<>(status.value(), message, null), headers, status);
    }
}
