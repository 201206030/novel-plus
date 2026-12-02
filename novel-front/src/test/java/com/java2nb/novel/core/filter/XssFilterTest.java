package com.java2nb.novel.core.filter;

import com.java2nb.novel.core.wrapper.XssHttpServletRequestWrapper;
import jakarta.servlet.FilterChain;
import jakarta.servlet.FilterConfig;
import jakarta.servlet.ServletRequest;
import jakarta.servlet.ServletResponse;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.util.Arrays;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

/**
 * XssFilter 单元测试：开关、排除路径的正则匹配与请求包装行为。
 */
class XssFilterTest {

    private XssFilter newFilter(String excludes, String enabled) {
        XssFilter filter = new XssFilter();
        FilterConfig config = mock(FilterConfig.class);
        when(config.getInitParameter("excludes")).thenReturn(excludes);
        when(config.getInitParameter("enabled")).thenReturn(enabled);
        filter.init(config);
        return filter;
    }

    private ServletRequest 捕获传给链的请求(XssFilter filter, String servletPath) throws Exception {
        HttpServletRequest request = mock(HttpServletRequest.class);
        when(request.getServletPath()).thenReturn(servletPath);
        ServletResponse response = mock(HttpServletResponse.class);
        FilterChain chain = mock(FilterChain.class);

        filter.doFilter(request, response, chain);

        ArgumentCaptor<ServletRequest> captor = ArgumentCaptor.forClass(ServletRequest.class);
        verify(chain).doFilter(captor.capture(), eq(response));
        return captor.getValue();
    }

    @Test
    void 初始化应解析排除列表与开关() {
        XssFilter filter = newFilter("/api/health,/actuator", "true");

        assertEquals(Arrays.asList("/api/health", "/actuator"), filter.excludes);
        assertTrue(filter.enabled);
    }

    @Test
    void 开关关闭时应放行原始请求() throws Exception {
        XssFilter filter = newFilter(null, "false");
        HttpServletRequest request = mock(HttpServletRequest.class);
        FilterChain chain = mock(FilterChain.class);

        filter.doFilter(request, mock(HttpServletResponse.class), chain);

        ArgumentCaptor<ServletRequest> captor = ArgumentCaptor.forClass(ServletRequest.class);
        verify(chain).doFilter(captor.capture(), any());
        assertSame(request, captor.getValue());
    }

    @Test
    void 未初始化的过滤器默认关闭并放行原始请求() throws Exception {
        XssFilter filter = new XssFilter();
        assertFalse(filter.enabled);
        assertTrue(filter.excludes.isEmpty());

        HttpServletRequest request = mock(HttpServletRequest.class);
        FilterChain chain = mock(FilterChain.class);
        filter.doFilter(request, mock(HttpServletResponse.class), chain);

        ArgumentCaptor<ServletRequest> captor = ArgumentCaptor.forClass(ServletRequest.class);
        verify(chain).doFilter(captor.capture(), any());
        assertSame(request, captor.getValue());
    }

    @Test
    void 开启后命中排除路径应放行原始请求() throws Exception {
        XssFilter filter = newFilter("/api/health,/actuator", "true");
        HttpServletRequest request = mock(HttpServletRequest.class);
        when(request.getServletPath()).thenReturn("/api/health/ping");

        FilterChain chain = mock(FilterChain.class);
        filter.doFilter(request, mock(HttpServletResponse.class), chain);

        ArgumentCaptor<ServletRequest> captor = ArgumentCaptor.forClass(ServletRequest.class);
        verify(chain).doFilter(captor.capture(), any());
        assertSame(request, captor.getValue(), "排除路径不应包装请求");
    }

    @Test
    void 开启后非排除路径应传入XSS包装请求() throws Exception {
        XssFilter filter = newFilter("/api/health", "true");

        ServletRequest passed = 捕获传给链的请求(filter, "/book/comment");

        assertTrue(passed instanceof XssHttpServletRequestWrapper);
    }

    @Test
    void 开启但排除列表为空时所有请求都应包装() throws Exception {
        XssFilter filter = newFilter(null, "true");

        assertTrue(捕获传给链的请求(filter, "/book/comment") instanceof XssHttpServletRequestWrapper);
    }

    @Test
    void 排除规则应以正则锚定开头避免误匹配() throws Exception {
        XssFilter filter = newFilter("/api", "true");

        assertTrue(捕获传给链的请求(filter, "/other/api") instanceof XssHttpServletRequestWrapper,
                "源码使用 ^ 前缀匹配，/other/api 不应被排除");
    }
}
