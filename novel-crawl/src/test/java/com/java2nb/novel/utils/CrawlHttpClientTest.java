package com.java2nb.novel.utils;

import com.java2nb.novel.core.utils.HttpUtil;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.MockedStatic;
import org.springframework.test.util.ReflectionTestUtils;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.times;

/**
 * CrawlHttpClient 内容有效性判断与重试逻辑测试（mock 静态 HTTP 工具）
 */
class CrawlHttpClientTest {

    @BeforeEach
    void clearRetryCount() {
        ThreadLocal<?> retryCount = (ThreadLocal<?>) ReflectionTestUtils.getField(CrawlHttpClient.class, "RETRY_COUNT");
        retryCount.remove();
    }

    @Test
    void 足量内容应直接返回且只请求一次() throws Exception {
        String body = "x".repeat(Constants.INVALID_HTML_LENGTH);
        try (MockedStatic<HttpUtil> mocked = mockStatic(HttpUtil.class)) {
            mocked.when(() -> HttpUtil.getByHttpClientWithChrome(anyString(), anyString())).thenReturn(body);

            assertEquals(body, new CrawlHttpClient().get("http://x", "UTF-8"));
            mocked.verify(() -> HttpUtil.getByHttpClientWithChrome(eq("http://x"), eq("UTF-8")), times(1));
        }
    }

    @Test
    void 内容过短应重试至上限后返回空() throws Exception {
        try (MockedStatic<HttpUtil> mocked = mockStatic(HttpUtil.class)) {
            mocked.when(() -> HttpUtil.getByHttpClientWithChrome(anyString(), anyString())).thenReturn("short");

            assertNull(new CrawlHttpClient().get("http://x", "UTF-8"));
            mocked.verify(() -> HttpUtil.getByHttpClientWithChrome(eq("http://x"), eq("UTF-8")),
                times(1 + Constants.HTTP_FAIL_RETRY_COUNT));
        }
    }

    @Test
    void 重试成功后计数未清零导致后续请求少一次重试() throws Exception {
        // 当前行为：RETRY_COUNT 只在重试耗尽时 remove，成功返回时残留计数
        String body = "x".repeat(Constants.INVALID_HTML_LENGTH);
        try (MockedStatic<HttpUtil> mocked = mockStatic(HttpUtil.class)) {
            mocked.when(() -> HttpUtil.getByHttpClientWithChrome(anyString(), anyString()))
                .thenReturn("short", body, "short", "short", "short");
            CrawlHttpClient client = new CrawlHttpClient();

            assertEquals(body, client.get("http://x", "UTF-8"));
            assertNull(client.get("http://y", "UTF-8"));
            mocked.verify(() -> HttpUtil.getByHttpClientWithChrome(eq("http://x"), eq("UTF-8")), times(2));
            mocked.verify(() -> HttpUtil.getByHttpClientWithChrome(eq("http://y"), eq("UTF-8")),
                times(Constants.HTTP_FAIL_RETRY_COUNT));
        }
    }
}
