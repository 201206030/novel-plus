package com.java2nb.novel.core.upload;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.script.RedisScript;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

/**
 * UploadApiRateLimiter 单元测试：开关、单用户窗口、全站窗口与 Redis 异常降级。
 */
class UploadApiRateLimiterTest {

    private StringRedisTemplate redisTemplate;
    private UploadRateLimitProperties properties;
    private UploadApiRateLimiter limiter;

    @BeforeEach
    void setUp() {
        redisTemplate = mock(StringRedisTemplate.class);
        properties = new UploadRateLimitProperties();
        limiter = new UploadApiRateLimiter(redisTemplate, properties);
    }

    @SuppressWarnings("unchecked")
    private void redisReturns(long count) {
        when(redisTemplate.execute(any(RedisScript.class), anyList(), any(Object[].class))).thenReturn(count);
    }

    @Test
    void 限流关闭时始终放行且不访问Redis() {
        properties.setEnabled(false);

        assertTrue(limiter.tryAcquire(1L));
        assertTrue(limiter.tryAcquire(1L));

        verifyNoInteractions(redisTemplate);
    }

    @Test
    void 未超过单用户与全站配额时放行() {
        redisReturns(1L);

        assertTrue(limiter.tryAcquire(1L));
    }

    @Test
    void 超过单用户配额时拒绝() {
        properties.setPerMinute(2);
        // 单用户窗口先累加返回 3，超过 2 次配额
        when(redisTemplate.execute(any(RedisScript.class), anyList(), any(Object[].class)))
            .thenReturn(3L, 1L);

        assertFalse(limiter.tryAcquire(1L));
    }

    @Test
    void 超过全站配额时拒绝() {
        properties.setPerMinute(100);
        properties.setGlobalPerMinute(5);
        // 单用户窗口正常，全站窗口超限
        when(redisTemplate.execute(any(RedisScript.class), anyList(), any(Object[].class)))
            .thenReturn(1L, 6L);

        assertFalse(limiter.tryAcquire(1L));
    }

    @Test
    void Redis异常时降级为进程内计数仍可放行() {
        when(redisTemplate.execute(any(RedisScript.class), anyList(), any(Object[].class)))
            .thenThrow(new RuntimeException("redis down"));

        assertTrue(limiter.tryAcquire(1L));
    }

    @Test
    void 不同用户各自独立计数() {
        redisReturns(1L);

        assertTrue(limiter.tryAcquire(1L));
        assertTrue(limiter.tryAcquire(2L));

        verify(redisTemplate, times(4)).execute(any(RedisScript.class), anyList(), any(Object[].class));
    }

    @Test
    void 限流参数默认值合理() {
        UploadRateLimitProperties defaults = new UploadRateLimitProperties();

        assertTrue(defaults.isEnabled());
        assertEquals(10, defaults.getPerMinute());
        assertEquals(200, defaults.getGlobalPerMinute());
    }
}
