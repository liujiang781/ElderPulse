package cn.elderpulse.config;

import cn.dev33.satoken.stp.StpUtil;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.script.DefaultRedisScript;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.servlet.HandlerInterceptor;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

import java.util.List;

@Configuration
@Profile("mysql & redis")
public class RedisRateLimits implements WebMvcConfigurer {
    // 同一脚本内计数并设置首个请求的过期时间，后续请求不会延长窗口。
    private static final DefaultRedisScript<Long> LIMIT = new DefaultRedisScript<>("""
            local count = redis.call('INCR', KEYS[1])
            if count == 1 then redis.call('EXPIRE', KEYS[1], 60) end
            if count > tonumber(ARGV[1]) then return math.max(1, redis.call('TTL', KEYS[1])) end
            return 0
            """, Long.class);

    private final StringRedisTemplate redis;
    private final int login;
    private final int records;
    private final int messages;

    RedisRateLimits(StringRedisTemplate redis,
            @Value("${elderpulse.limits.login:30}") int login,
            @Value("${elderpulse.limits.records:120}") int records,
            @Value("${elderpulse.limits.messages:60}") int messages) {
        if (Math.min(login, Math.min(records, messages)) < 1)
            throw new IllegalArgumentException("每分钟请求上限必须为正数");
        this.redis = redis;
        this.login = login;
        this.records = records;
        this.messages = messages;
    }

    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        registry.addInterceptor(limit("login", login, true)).addPathPatterns("/api/auth/login");
        // 排在 WebConfig 登录与账号状态校验之后，按账号跨令牌计数。
        registry.addInterceptor(limit("records", records, false)).order(10)
                .addPathPatterns("/api/elders/{elder}/records");
        registry.addInterceptor(limit("messages", messages, false)).order(10)
                .addPathPatterns("/api/conversations/{peer}/messages");
    }

    private HandlerInterceptor limit(String scope, int maximum, boolean byAddress) {
        return new HandlerInterceptor() {
            @Override
            public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) {
                if (!"POST".equals(request.getMethod())) return true;
                String actor = byAddress ? request.getRemoteAddr() : StpUtil.getLoginIdAsString();
                Long retry = redis.execute(LIMIT, List.of("elderpulse:limit:" + scope + ":" + actor),
                        Integer.toString(maximum));
                if (retry != null && retry > 0) {
                    response.setHeader(HttpHeaders.RETRY_AFTER, retry.toString());
                    throw new ResponseStatusException(HttpStatus.TOO_MANY_REQUESTS, "请求过于频繁，请稍后重试");
                }
                return true;
            }
        };
    }
}
