package com.java2nb.novel.core.utils;

import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

/**
 * CookieUtil 单元测试：读取与写入 Cookie，依赖 Mockito 模拟 Servlet API。
 */
class CookieUtilTest {

    @Test
    void 读取Cookie应按名称命中并返回对应值() {
        HttpServletRequest request = mock(HttpServletRequest.class);
        when(request.getCookies()).thenReturn(new Cookie[]{
                new Cookie("other", "ignore"),
                new Cookie(Constants.USER_CLIENT_MARK_KEY, "client-abc")
        });

        assertEquals("client-abc", CookieUtil.getCookie(request, Constants.USER_CLIENT_MARK_KEY));
    }

    @Test
    void 无Cookie或名称不匹配时应返回null() {
        HttpServletRequest request = mock(HttpServletRequest.class);
        when(request.getCookies()).thenReturn(null);
        assertNull(CookieUtil.getCookie(request, "missing"));

        when(request.getCookies()).thenReturn(new Cookie[]{new Cookie("a", "1")});
        assertNull(CookieUtil.getCookie(request, "missing"));
    }

    @Test
    void 写入Cookie应添加根路径且保留名称与值() {
        HttpServletResponse response = mock(HttpServletResponse.class);

        CookieUtil.setCookie(response, "k", "v");

        ArgumentCaptor<Cookie> captor = ArgumentCaptor.forClass(Cookie.class);
        verify(response).addCookie(captor.capture());
        Cookie cookie = captor.getValue();
        assertEquals("k", cookie.getName());
        assertEquals("v", cookie.getValue());
        assertEquals("/", cookie.getPath());
        assertTrue(cookie.getMaxAge() >= -1);
    }

    @Test
    void 写入Cookie仅调用一次addCookie() {
        HttpServletResponse response = mock(HttpServletResponse.class);

        CookieUtil.setCookie(response, "k", "v");

        verify(response, times(1)).addCookie(any(Cookie.class));
        verifyNoMoreInteractions(response);
    }
}
