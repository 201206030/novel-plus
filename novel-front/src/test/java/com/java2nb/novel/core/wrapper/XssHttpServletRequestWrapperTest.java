package com.java2nb.novel.core.wrapper;

import jakarta.servlet.http.HttpServletRequest;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

/**
 * XssHttpServletRequestWrapper 单元测试：getParameterValues 的尖括号转义行为。
 */
class XssHttpServletRequestWrapperTest {

    @Test
    void 参数值应把尖括号转义为HTML实体() {
        HttpServletRequest request = mock(HttpServletRequest.class);
        when(request.getParameterValues("q")).thenReturn(new String[]{
                "<script>alert(1)</script>", "a>b<c"
        });

        XssHttpServletRequestWrapper wrapper = new XssHttpServletRequestWrapper(request);

        assertArrayEquals(new String[]{
                "&lt;script&gt;alert(1)&lt;/script&gt;", "a&gt;b&lt;c"
        }, wrapper.getParameterValues("q"));
    }

    @Test
    void 参数不存在时应返回null() {
        HttpServletRequest request = mock(HttpServletRequest.class);
        when(request.getParameterValues("missing")).thenReturn(null);

        assertNull(new XssHttpServletRequestWrapper(request).getParameterValues("missing"));
    }

    @Test
    void 空参数数组应保持为空数组() {
        HttpServletRequest request = mock(HttpServletRequest.class);
        when(request.getParameterValues("empty")).thenReturn(new String[0]);

        assertArrayEquals(new String[0], new XssHttpServletRequestWrapper(request).getParameterValues("empty"));
    }

    @Test
    void 清洗应生成新数组而不修改原始参数值() {
        HttpServletRequest request = mock(HttpServletRequest.class);
        String[] original = {"<b>x</b>"};
        when(request.getParameterValues("q")).thenReturn(original);

        XssHttpServletRequestWrapper wrapper = new XssHttpServletRequestWrapper(request);
        String[] cleaned = wrapper.getParameterValues("q");

        assertNotSame(original, cleaned);
        assertEquals("<b>x</b>", original[0], "不应就地修改底层请求的参数数组");
        assertEquals("&lt;b&gt;x&lt;/b&gt;", cleaned[0]);
    }

    @Test
    void getParameter未覆写应返回原始值() {
        HttpServletRequest request = mock(HttpServletRequest.class);
        when(request.getParameter("q")).thenReturn("<b>raw</b>");

        XssHttpServletRequestWrapper wrapper = new XssHttpServletRequestWrapper(request);

        assertEquals("<b>raw</b>", wrapper.getParameter("q"),
                "源码仅覆写了 getParameterValues，getParameter 直接透传底层值");
    }
}
