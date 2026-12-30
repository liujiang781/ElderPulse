package cn.elderpulse.config;

import cn.dev33.satoken.dao.SaTokenDaoForRedisTemplate;
import cn.elderpulse.modules.health.model.entity.MetricDict;
import java.time.Duration;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.cache.annotation.EnableCaching;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;
import org.springframework.data.redis.cache.RedisCacheConfiguration;
import org.springframework.data.redis.cache.RedisCacheManager;
import org.springframework.data.redis.connection.RedisConnectionFactory;
import org.springframework.data.redis.serializer.Jackson2JsonRedisSerializer;
import org.springframework.data.redis.serializer.RedisSerializationContext.SerializationPair;

@Configuration
@Profile("mysql & redis")
@EnableCaching
public class RedisConfig {
    @Bean
    SaTokenDaoForRedisTemplate redisSessionDao() {
        return new SaTokenDaoForRedisTemplate();
    }

    @Bean
    RedisCacheManager metricCacheManager(RedisConnectionFactory factory,
            @Value("${elderpulse.metric-ttl:60s}") Duration ttl) {
        if (ttl.isNegative() || ttl.isZero()) throw new IllegalArgumentException("指标缓存有效期必须大于零");
        var config = RedisCacheConfiguration.defaultCacheConfig()
                .prefixCacheNameWith("elderpulse:v1:")
                .serializeValuesWith(SerializationPair.fromSerializer(new Jackson2JsonRedisSerializer<>(MetricDict.class)))
                .entryTtl(ttl).disableCachingNullValues();
        return RedisCacheManager.builder(factory).withCacheConfiguration("metrics", config)
                .disableCreateOnMissingCache().build();
    }
}
