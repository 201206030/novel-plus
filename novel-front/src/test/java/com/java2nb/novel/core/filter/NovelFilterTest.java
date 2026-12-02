package com.java2nb.novel.core.filter;

import com.java2nb.novel.core.cache.CacheKey;
import com.java2nb.novel.core.cache.CacheService;
import com.java2nb.novel.core.utils.Constants;
import com.java2nb.novel.core.utils.SpringUtil;
import com.java2nb.novel.core.utils.ThreadLocalUtil;
import jakarta.servlet.FilterChain;
import jakarta.servlet.FilterConfig;
import jakarta.servlet.http.Cookie;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.mockito.MockedStatic;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

import java.lang.reflect.Field;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

/**
 * NovelFilter 单元测试：本地图片直出、CORS 预检、客户端标识 Cookie 与模板选择。
 */
class NovelFilterTest {

    @TempDir
    Path picDir;

    private NovelFilter filter;

    @BeforeEach
    void 初始化过滤器() {
        filter = new NovelFilter();
        FilterConfig filterConfig = mock(FilterConfig.class);
        when(filterConfig.getInitParameter("picSavePath")).thenReturn(picDir.toString());
        filter.init(filterConfig);
    }

    @AfterEach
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

    private Path 写入本地图片() throws Exception {
        Path file = picDir.resolve("localPic").resolve("a.txt");
        Files.createDirectories(file.getParent());
        Files.writeString(file, "image-bytes");
        return file;
    }

    @Test
    void 本地图片请求应直接输出文件且不进入过滤器链() throws Exception {
        写入本地图片();
        MockHttpServletRequest req = new MockHttpServletRequest("GET", "/localPic/a.txt");
        MockHttpServletResponse resp = new MockHttpServletResponse();
        FilterChain chain = mock(FilterChain.class);

        filter.doFilter(req, resp, chain);

        verifyNoInteractions(chain);
        assertEquals("image-bytes", resp.getContentAsString());
        assertNotNull(resp.getHeader("expires"), "本地图片应设置 10 天缓存头");
    }

    @Test
    void 本地图片请求携带Origin时应补充CORS响应头() throws Exception {
        写入本地图片();
        MockHttpServletRequest req = new MockHttpServletRequest("GET", "/localPic/a.txt");
        req.addHeader("Origin", "https://example.com");
        MockHttpServletResponse resp = new MockHttpServletResponse();

        filter.doFilter(req, resp, mock(FilterChain.class));

        assertEquals("https://example.com", resp.getHeader("Access-Control-Allow-Origin"));
        assertEquals("Origin", resp.getHeader("Vary"));
        assertEquals("true", resp.getHeader("Access-Control-Allow-Credentials"));
    }

    @Test
    void 本地图片OPTIONS预检应返回204且不读取文件() throws Exception {
        MockHttpServletRequest req = new MockHttpServletRequest("OPTIONS", "/localPic/missing.txt");
        req.addHeader("Origin", "https://example.com");
        MockHttpServletResponse resp = new MockHttpServletResponse();
        FilterChain chain = mock(FilterChain.class);

        filter.doFilter(req, resp, chain);

        assertEquals(204, resp.getStatus());
        assertEquals("GET, OPTIONS", resp.getHeader("Access-Control-Allow-Methods"));
        assertEquals("*", resp.getHeader("Access-Control-Allow-Headers"));
        assertNull(resp.getHeader("expires"), "预检请求不应设置缓存头");
        verifyNoInteractions(chain);
    }

    @Test
    void 普通请求缺少客户端标识时应写入Cookie并放行() throws Exception {
        MockHttpServletRequest req = new MockHttpServletRequest("GET", "/index");
        MockHttpServletResponse resp = new MockHttpServletResponse();
        FilterChain chain = mock(FilterChain.class);

        try (MockedStatic<SpringUtil> spring = mock缓存服务(mock(CacheService.class))) {
            filter.doFilter(req, resp, chain);
        }

        verify(chain).doFilter(req, resp);
        Cookie[] cookies = resp.getCookies();
        assertNotNull(cookies);
        assertEquals(1, cookies.length);
        assertEquals(Constants.USER_CLIENT_MARK_KEY, cookies[0].getName());
        assertEquals(32, cookies[0].getValue().length(), "客户端标识应为 32 位 UUID");
        assertEquals("/", cookies[0].getPath());
    }

    @Test
    void 普通请求已有客户端标识时不应重复写Cookie() throws Exception {
        MockHttpServletRequest req = new MockHttpServletRequest("GET", "/index");
        req.setCookies(new Cookie(Constants.USER_CLIENT_MARK_KEY, "existing-client"));
        MockHttpServletResponse resp = new MockHttpServletResponse();
        FilterChain chain = mock(FilterChain.class);

        try (MockedStatic<SpringUtil> spring = mock缓存服务(mock(CacheService.class))) {
            filter.doFilter(req, resp, chain);
        }

        verify(chain).doFilter(req, resp);
        assertEquals(0, resp.getCookies().length);
        assertEquals("existing-client", threadLocal("clientId").get());
    }

    @Test
    void 参数to为pc时应强制写入PC模板缓存() throws Exception {
        MockHttpServletRequest req = new MockHttpServletRequest("GET", "/index");
        req.setCookies(new Cookie(Constants.USER_CLIENT_MARK_KEY, "client-pc"));
        req.setParameter("to", "pc");
        CacheService cacheService = mock(CacheService.class);
        FilterChain chain = mock(FilterChain.class);

        try (MockedStatic<SpringUtil> spring = mock缓存服务(cacheService)) {
            filter.doFilter(req, respSafe(), chain);
        }

        verify(cacheService).set(CacheKey.TEMPLATE_DIR_KEY + "client-pc", "", 60 * 60 * 24);
        verify(chain).doFilter(eq(req), any());
    }

    @Test
    void 参数to为mobile时应强制写入手机模板缓存() throws Exception {
        MockHttpServletRequest req = new MockHttpServletRequest("GET", "/index");
        req.setCookies(new Cookie(Constants.USER_CLIENT_MARK_KEY, "client-mobile"));
        req.setParameter("to", "mobile");
        CacheService cacheService = mock(CacheService.class);

        try (MockedStatic<SpringUtil> spring = mock缓存服务(cacheService)) {
            filter.doFilter(req, respSafe(), mock(FilterChain.class));
        }

        verify(cacheService).set(CacheKey.TEMPLATE_DIR_KEY + "client-mobile", "mobile/", 60 * 60 * 24);
    }

    @Test
    void 手机浏览器自动识别应设置手机模板目录() throws Exception {
        MockHttpServletRequest req = new MockHttpServletRequest("GET", "/index");
        req.setCookies(new Cookie(Constants.USER_CLIENT_MARK_KEY, "client-ua"));
        req.addHeader("User-Agent", "Mozilla/5.0 (iPhone; CPU iPhone OS 17_0 like Mac OS X)");

        try (MockedStatic<SpringUtil> spring = mock缓存服务(mock(CacheService.class))) {
            filter.doFilter(req, respSafe(), mock(FilterChain.class));
        }

        assertEquals("mobile/", threadLocal("templateDir").get());
    }

    @Test
    void PC浏览器自动识别应设置空模板目录() throws Exception {
        MockHttpServletRequest req = new MockHttpServletRequest("GET", "/index");
        req.setCookies(new Cookie(Constants.USER_CLIENT_MARK_KEY, "client-ua"));
        req.addHeader("User-Agent", "Mozilla/5.0 (Windows NT 10.0; Win64; x64)");

        try (MockedStatic<SpringUtil> spring = mock缓存服务(mock(CacheService.class))) {
            filter.doFilter(req, respSafe(), mock(FilterChain.class));
        }

        assertEquals("", threadLocal("templateDir").get());
    }

    private MockHttpServletResponse respSafe() {
        return new MockHttpServletResponse();
    }
}
