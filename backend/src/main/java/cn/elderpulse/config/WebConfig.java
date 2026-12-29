package cn.elderpulse.config;

import cn.dev33.satoken.interceptor.SaInterceptor;
import cn.dev33.satoken.context.SaHolder;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.web.cors.CorsUtils;
import cn.dev33.satoken.stp.StpUtil;
import cn.elderpulse.security.AccessDirectory;
import java.util.Optional;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.CorsRegistry;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

@Configuration
public class WebConfig implements WebMvcConfigurer {
    private final Optional<AccessDirectory> directory;

    public WebConfig(Optional<AccessDirectory> directory) {
        this.directory = directory;
    }
    @Value("${elderpulse.origins}")
    private String[] origins;

    @Override
    public void addCorsMappings(CorsRegistry registry) {
        registry.addMapping("/api/**").allowedOrigins(origins)
                .allowedMethods("GET", "POST", "PUT", "PATCH", "DELETE", "OPTIONS")
                .allowedHeaders("Authorization", "Content-Type")
                .exposedHeaders("X-Trace-Id", "Retry-After");
    }

    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        // 只放行明确列出的入口，避免以后增加的业务接口意外匿名开放。
        registry.addInterceptor(new SaInterceptor(handler -> {
            // 浏览器预检不携带令牌。交给 Spring 校验来源、方法和请求头，后续业务请求仍需登录。
            if (CorsUtils.isPreFlightRequest((HttpServletRequest) SaHolder.getRequest().getSource())) return;
            StpUtil.checkLogin();
            if (directory.flatMap(d -> d.activeRole(StpUtil.getLoginIdAsLong())).isEmpty()) {
                throw new ResponseStatusException(HttpStatus.FORBIDDEN, "账号不可用");
            }
        }))
                .addPathPatterns("/api/**")
                .excludePathPatterns("/api/auth/login", "/api/demo/records", "/api/demo/preview");
    }
}
