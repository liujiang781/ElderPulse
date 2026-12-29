package cn.elderpulse;

import cn.dev33.satoken.SaManager;
import cn.dev33.satoken.dao.SaTokenDaoForRedisTemplate;
import cn.elderpulse.modules.health.service.MetricCatalog;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import java.util.UUID;
import java.time.Duration;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

// 仅在独立 Redis 和样例 MySQL 上运行，不清空共享数据库。
@SpringBootTest(properties = {"elderpulse.limits.login=2", "elderpulse.limits.records=1",
        "elderpulse.limits.messages=1"})
@AutoConfigureMockMvc
@ActiveProfiles({"mysql", "redis"})
@EnabledIfEnvironmentVariable(named = "ELDERPULSE_TEST_MYSQL", matches = "true")
@EnabledIfEnvironmentVariable(named = "ELDERPULSE_TEST_REDIS", matches = "true")
@DirtiesContext
class RedisWorkflowTest {
    @Autowired MockMvc mvc;
    @Autowired StringRedisTemplate redis;
    @Autowired ObjectMapper json;
    @Autowired MetricCatalog metrics;

    @Test void sharedSessionsAndLimits() throws Exception {
        assertInstanceOf(SaTokenDaoForRedisTemplate.class, SaManager.getSaTokenDao());
        String client = "test-" + UUID.randomUUID();
        var login = post("/api/auth/login").with(req -> { req.setRemoteAddr(client); return req; })
                .contentType("application/json").content("""
                        {"username":"doc_zhang","password":"ElderPulse@2026"}
                        """);
        String[] tokens = new String[2];
        for (int i = 0; i < 2; i++) {
            var result = mvc.perform(login).andExpect(status().isOk()).andReturn();
            tokens[i] = "Bearer " + json.readTree(result.getResponse().getContentAsByteArray())
                    .at("/data/accessToken").asText();
        }
        mvc.perform(login).andExpect(status().isTooManyRequests())
                .andExpect(header().exists("Retry-After")).andExpect(jsonPath("$.code").value(429));
        assertTrue(redis.getExpire("elderpulse:limit:login:" + client) > 0);
        var me = mvc.perform(get("/api/auth/me").header("Authorization", tokens[0]))
                .andExpect(status().isOk()).andReturn();
        String id = json.readTree(me.getResponse().getContentAsByteArray()).at("/data/userId").asText();
        assertFalse(id.isBlank());
        for (String scope : new String[]{"records", "messages"}) {
            String path = scope.equals("records") ? "/api/elders/3/records" : "/api/conversations/3/messages";
            String key = "elderpulse:limit:" + scope + ":" + id;
            redis.delete(key);
            try {
                mvc.perform(post(path).header("Authorization", tokens[0]).contentType("application/json")
                        .content("{}")).andExpect(status().isBadRequest());
                mvc.perform(post(path).header("Authorization", tokens[1])).andExpect(status().isTooManyRequests());
                assertTrue(redis.getExpire(key) > 0);
            } finally {
                redis.delete(key);
            }
        }
        for (String token : tokens) {
            mvc.perform(post("/api/auth/logout").header("Authorization", token)).andExpect(status().isOk());
            mvc.perform(get("/api/auth/me").header("Authorization", token)).andExpect(status().isUnauthorized());
        }
    }

    @Test void metricCacheHasExpiryAndTypedValues() {
        String key = "elderpulse:v1:metrics::SYS_BP";
        redis.delete(key);
        var first = metrics.forStats("SYS_BP");
        assertTrue(redis.getExpire(key) > 0);
        // 缩短已缓存条目的有效期，命中时不应执行重新写入或续期。
        redis.expire(key, Duration.ofSeconds(10));
        var second = metrics.forStats("SYS_BP");
        assertTrue(redis.getExpire(key) <= 10);
        assertEquals(first.getMetricId(), second.getMetricId());
        assertEquals(first.getInputMin(), second.getInputMin());
        assertEquals("mmHg", second.getUnit());
        redis.delete(key);
        assertEquals(first.getMetricId(), metrics.forStats("SYS_BP").getMetricId());
        assertTrue(redis.getExpire(key) > 0);
    }
}
