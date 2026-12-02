package com.java2nb.novel.core.utils;

import jakarta.servlet.http.HttpServletRequest;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

/**
 * BrowserUtil 单元测试：User-Agent 移动端识别。
 */
class BrowserUtilTest {

    private HttpServletRequest requestWith(String userAgent) {
        HttpServletRequest request = mock(HttpServletRequest.class);
        when(request.getHeader("User-Agent")).thenReturn(userAgent);
        return request;
    }

    @Test
    void isMobile_shouldDetectIphone() {
        assertTrue(BrowserUtil.isMobile(requestWith("Mozilla/5.0 (iPhone; CPU iPhone OS 17_0 like Mac OS X)")));
    }

    @Test
    void isMobile_shouldDetectAndroid() {
        assertTrue(BrowserUtil.isMobile(requestWith("Mozilla/5.0 (Linux; Android 13) AppleWebKit/537.36")));
    }

    @Test
    void isMobile_shouldDetectLowercaseKeywords() {
        assertTrue(BrowserUtil.isMobile(requestWith("some MOBILE browser")));
        assertTrue(BrowserUtil.isMobile(requestWith("Mozilla/5.0 (Windows Phone)")));
    }

    @Test
    void isMobile_shouldRejectDesktopBrowser() {
        assertFalse(BrowserUtil.isMobile(requestWith("Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36")));
        assertFalse(BrowserUtil.isMobile(requestWith("Mozilla/5.0 (Macintosh; Intel Mac OS X 10_15_7)")));
    }

    @Test
    void isMobile_shouldRejectNullUserAgent() {
        assertFalse(BrowserUtil.isMobile(requestWith(null)));
    }

    @Test
    void isMobile_shouldUseIndexOfGreaterThanZero() {
        // 源码用 indexOf(mobileAgent) > 0：
        // "iphone" 虽然 "iphone" 关键词在下标 0 不命中，但 "phone" 在下标 2 会命中
        assertTrue(BrowserUtil.isMobile(requestWith("iphone")));
        // 构造一个只在开头含关键词、后续无其他关键词的 UA：下标 0 的命中被 >0 排除
        assertFalse(BrowserUtil.isMobile(requestWith("java")));
    }
}
