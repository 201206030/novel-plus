package com.java2nb.novel.core.utils;

import jakarta.servlet.http.HttpServletRequest;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

/**
 * IpUtil 单元测试：按请求头优先级提取真实 IP。
 */
class IpUtilTest {

    private HttpServletRequest request() {
        return mock(HttpServletRequest.class);
    }

    @Test
    @DisplayName("getRealIp_优先使用X-Real-IP")
    void getRealIp_shouldPreferXRealIp() {
        HttpServletRequest request = request();
        when(request.getHeader("X-Real-IP")).thenReturn("1.1.1.1");
        when(request.getHeader("X-Forwarded-For")).thenReturn("2.2.2.2");
        when(request.getRemoteAddr()).thenReturn("3.3.3.3");

        assertEquals("1.1.1.1", IpUtil.getRealIp(request));
        verify(request, never()).getRemoteAddr();
    }

    @Test
    @DisplayName("getRealIp_X-Real-IP无效时依次回退各级请求头")
    void getRealIp_shouldFallbackThroughHeaders() {
        HttpServletRequest request = request();
        when(request.getHeader("X-Real-IP")).thenReturn("unknown");
        when(request.getHeader("X-Forwarded-For")).thenReturn("");
        when(request.getHeader("Proxy-Client-IP")).thenReturn(null);
        when(request.getHeader("WL-Proxy-Client-IP")).thenReturn("4.4.4.4");
        when(request.getRemoteAddr()).thenReturn("5.5.5.5");

        assertEquals("4.4.4.4", IpUtil.getRealIp(request));
        verify(request, never()).getRemoteAddr();
    }

    @Test
    @DisplayName("getRealIp_所有请求头均缺失时返回远程地址")
    void getRealIp_shouldFallbackToRemoteAddr() {
        HttpServletRequest request = request();
        when(request.getRemoteAddr()).thenReturn("127.0.0.1");

        assertEquals("127.0.0.1", IpUtil.getRealIp(request));
    }

    @Test
    @DisplayName("getRealIp_unknown大小写不敏感")
    void getRealIp_shouldIgnoreUnknownCaseInsensitively() {
        HttpServletRequest request = request();
        when(request.getHeader("X-Real-IP")).thenReturn("UNKNOWN");
        when(request.getHeader("X-Forwarded-For")).thenReturn("6.6.6.6");

        assertEquals("6.6.6.6", IpUtil.getRealIp(request));
    }

    @Test
    @DisplayName("getRealIp_多级代理只取逗号前第一个IP")
    void getRealIp_shouldTakeFirstIpOfChain() {
        HttpServletRequest request = request();
        when(request.getHeader("X-Real-IP")).thenReturn("7.7.7.7, 8.8.8.8, 9.9.9.9");

        assertEquals("7.7.7.7", IpUtil.getRealIp(request));
    }

    @Test
    @DisplayName("getRealIp_请求头全为null时返回null")
    void getRealIp_shouldReturnNullWhenEverythingMissing() {
        HttpServletRequest request = request();
        when(request.getRemoteAddr()).thenReturn(null);

        assertNull(IpUtil.getRealIp(request));
    }
}
