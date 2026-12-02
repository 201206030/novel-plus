package com.java2nb.novel.core.cache;

import com.java2nb.novel.core.cache.impl.RedisServiceImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.ValueOperations;

import java.util.List;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

/**
 * RedisServiceImpl 单元测试：字符串/对象/列表读写、过期设置与删除，
 * 依赖的 RedisTemplate 全部以 Mock 替代，验证缓存层的序列化与委托行为。
 */
class RedisServiceImplTest {

    private StringRedisTemplate redisTemplate;
    private ValueOperations<String, String> valueOperations;
    private RedisServiceImpl cacheService;

    @SuppressWarnings("unchecked")
    @BeforeEach
    void setUp() {
        redisTemplate = mock(StringRedisTemplate.class);
        valueOperations = mock(ValueOperations.class);
        when(redisTemplate.opsForValue()).thenReturn(valueOperations);

        cacheService = new RedisServiceImpl(redisTemplate);
        cacheService.init();
    }

    @Test
    void 字符串读写直接委托Redis() {
        when(valueOperations.get("k")).thenReturn("v");

        cacheService.set("k", "v");

        assertEquals("v", cacheService.get("k"));
        verify(valueOperations).set("k", "v");
    }

    @Test
    void 带超时的写入使用秒为单位() {
        cacheService.set("k", "v", 60L);

        verify(valueOperations).set("k", "v", 60L, TimeUnit.SECONDS);
    }

    @Test
    void 读取不存在的键返回null() {
        when(valueOperations.get("missing")).thenReturn(null);

        assertNull(cacheService.get("missing"));
        assertNull(cacheService.getObject("missing", String.class));
        assertNull(cacheService.getList("missing", String.class));
    }

    @Test
    void 对象写入序列化为JSON并可读回() {
        when(valueOperations.get("obj")).thenReturn("{\"name\":\"长夜行\",\"id\":9}");

        Sample sample = cacheService.getObject("obj", Sample.class);

        assertNotNull(sample);
        assertEquals("长夜行", sample.getName());
        assertEquals(9, sample.getId());
    }

    @Test
    void 对象写入时null值不落缓存() {
        cacheService.setObject("obj", null);
        cacheService.setObject("obj", null, 10L);

        verify(valueOperations, never()).set(anyString(), anyString());
        verify(valueOperations, never()).set(anyString(), anyString(), anyLong(), any());
    }

    @Test
    void 列表写入后可反序列化为集合() {
        when(valueOperations.get("list")).thenReturn("[{\"name\":\"a\",\"id\":1},{\"name\":\"b\",\"id\":2}]");

        List<Sample> list = cacheService.getList("list", Sample.class);

        assertEquals(2, list.size());
        assertEquals("a", list.get(0).getName());
        assertEquals(2, list.get(1).getId());
    }

    @Test
    void JSON损坏时抛出运行时异常() {
        when(valueOperations.get("bad")).thenReturn("not-a-json");

        assertThrows(RuntimeException.class, () -> cacheService.getObject("bad", Sample.class));
        assertThrows(RuntimeException.class, () -> cacheService.getList("bad", Sample.class));
    }

    @Test
    void 删除与存在性判断委托Redis() {
        when(redisTemplate.hasKey("k")).thenReturn(true);

        cacheService.del("k");

        assertTrue(cacheService.contains("k"));
        verify(redisTemplate).delete("k");
    }

    @Test
    void 设置过期时间使用秒为单位() {
        cacheService.expire("k", 120L);

        verify(redisTemplate).expire("k", 120L, TimeUnit.SECONDS);
    }

    /**
     * 序列化样本
     */
    public static class Sample {
        private String name;
        private int id;

        public String getName() {
            return name;
        }

        public void setName(String name) {
            this.name = name;
        }

        public int getId() {
            return id;
        }

        public void setId(int id) {
            this.id = id;
        }
    }
}
