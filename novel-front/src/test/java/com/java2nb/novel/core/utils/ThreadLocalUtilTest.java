package com.java2nb.novel.core.utils;

import com.java2nb.novel.core.cache.CacheKey;
import com.java2nb.novel.core.cache.CacheService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.MockedStatic;

import java.lang.reflect.Field;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

/**
 * ThreadLocalUtil 单元测试：模板目录与客户端 ID 的读取优先级、线程隔离与清理。
 *
 * <p>源码没有公开的 remove 方法，清理行为通过反射访问内部 ThreadLocal 验证。</p>
 */
class ThreadLocalUtilTest {

    @BeforeEach
    void 清理线程局部变量() throws Exception {
        threadLocal("templateDir").remove();
        threadLocal("clientId").remove();
    }

    @SuppressWarnings("unchecked")
    private ThreadLocal<String> threadLocal(String name) throws Exception {
        Field field = ThreadLocalUtil.class.getDeclaredField(name);
        field.setAccessible(true);
        return (ThreadLocal<String>) field.get(null);
    }

    private MockedStatic<SpringUtil> mock缓存服务(CacheService cacheService) {
        MockedStatic<SpringUtil> spring = mockStatic(SpringUtil.class);
        spring.when(() -> SpringUtil.getBean(CacheService.class)).thenReturn(cacheService);
        return spring;
    }

    @Test
    void 未设置模板目录且缓存未命中时应返回null() {
        try (MockedStatic<SpringUtil> spring = mock缓存服务(mock(CacheService.class))) {
            assertNull(ThreadLocalUtil.getTemplateDir());
        }
    }

    @Test
    void 设置模板目录后缓存未命中应返回该目录() {
        try (MockedStatic<SpringUtil> spring = mock缓存服务(mock(CacheService.class))) {
            ThreadLocalUtil.setTemplateDir("mobile/");
            assertEquals("mobile/", ThreadLocalUtil.getTemplateDir());
        }
    }

    @Test
    void 缓存命中时应优先返回缓存中的模板目录() {
        CacheService cacheService = mock(CacheService.class);
        String key = CacheKey.TEMPLATE_DIR_KEY + "client-x";
        when(cacheService.get(key)).thenReturn("cache-pc/");

        try (MockedStatic<SpringUtil> spring = mock缓存服务(cacheService)) {
            ThreadLocalUtil.setClientId("client-x");
            ThreadLocalUtil.setTemplateDir("mobile/");

            assertEquals("cache-pc/", ThreadLocalUtil.getTemplateDir());
            verify(cacheService).get(key);
        }
    }

    @Test
    void 模板目录与客户端ID在线程间应隔离() throws Exception {
        ThreadLocalUtil.setTemplateDir("main-dir");
        ThreadLocalUtil.setClientId("main-client");
        assertEquals("main-dir", threadLocal("templateDir").get());
        assertEquals("main-client", threadLocal("clientId").get());

        AtomicReference<String> dirInOtherThread = new AtomicReference<>();
        AtomicReference<String> idInOtherThread = new AtomicReference<>();
        Thread other = new Thread(() -> {
            try {
                dirInOtherThread.set(threadLocal("templateDir").get());
                idInOtherThread.set(threadLocal("clientId").get());
            } catch (Exception e) {
                throw new RuntimeException(e);
            }
        });
        other.start();
        other.join();

        assertNull(dirInOtherThread.get(), "新线程不应继承主线程的模板目录");
        assertNull(idInOtherThread.get(), "新线程不应继承主线程的客户端 ID");
        assertEquals("main-dir", threadLocal("templateDir").get());
    }

    @Test
    void 内部ThreadLocal移除后应清空模板目录() throws Exception {
        try (MockedStatic<SpringUtil> spring = mock缓存服务(mock(CacheService.class))) {
            ThreadLocalUtil.setTemplateDir("mobile/");
            assertEquals("mobile/", ThreadLocalUtil.getTemplateDir());

            threadLocal("templateDir").remove();
            assertNull(ThreadLocalUtil.getTemplateDir(), "清理后应回退为 null 而不是残留旧值");
        }
    }
}
