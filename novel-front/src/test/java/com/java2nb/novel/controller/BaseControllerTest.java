package com.java2nb.novel.controller;

import com.java2nb.novel.core.bean.UserDetails;
import com.java2nb.novel.core.utils.JwtTokenUtil;
import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletRequest;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * 前台控制器基类单元测试。
 *
 * <p>覆盖：token 读取优先级（Cookie 优先于请求头）、空 token 时不解析 JWT、解析结果透传。</p>
 */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class BaseControllerTest {

    @Mock
    private JwtTokenUtil jwtTokenUtil;

    @Mock
    private HttpServletRequest request;

    /**
     * 暴露 protected 方法供测试调用
     */
    private static class ExposedController extends BaseController {
        String token(HttpServletRequest request) {
            return getToken(request);
        }

        UserDetails userDetails(HttpServletRequest request) {
            return getUserDetails(request);
        }
    }

    private ExposedController controller;

    @BeforeEach
    void setUp() {
        controller = new ExposedController();
        controller.setJwtTokenUtil(jwtTokenUtil);
    }

    @Test
    @DisplayName("Cookie 中存在 Authorization 时优先取 Cookie 值")
    void getTokenFromCookie() {
        when(request.getCookies()).thenReturn(new Cookie[]{new Cookie("Authorization", "cookie-token")});

        assertThat(controller.token(request)).isEqualTo("cookie-token");
        verify(request, never()).getHeader(anyString());
    }

    @Test
    @DisplayName("无 Cookie 时回退到请求头 Authorization")
    void getTokenFromHeader() {
        when(request.getCookies()).thenReturn(null);
        when(request.getHeader("Authorization")).thenReturn("header-token");

        assertThat(controller.token(request)).isEqualTo("header-token");
    }

    @Test
    @DisplayName("Cookie 与请求头都没有时返回 null")
    void getTokenWhenAbsent() {
        when(request.getCookies()).thenReturn(new Cookie[]{new Cookie("other", "x")});
        when(request.getHeader("Authorization")).thenReturn(null);

        assertThat(controller.token(request)).isNull();
    }

    @Test
    @DisplayName("token 为空串时不解析 JWT，直接返回 null")
    void getUserDetailsWithBlankToken() {
        when(request.getCookies()).thenReturn(null);
        when(request.getHeader("Authorization")).thenReturn("   ");

        assertThat(controller.userDetails(request)).isNull();
        verify(jwtTokenUtil, never()).getUserDetailsFromToken(anyString());
    }

    @Test
    @DisplayName("token 有效时透传 JWT 解析结果")
    void getUserDetailsWithToken() {
        UserDetails details = new UserDetails();
        details.setId(9L);
        details.setUsername("13812345678");
        when(request.getCookies()).thenReturn(new Cookie[]{new Cookie("Authorization", "valid-token")});
        when(jwtTokenUtil.getUserDetailsFromToken("valid-token")).thenReturn(details);

        assertThat(controller.userDetails(request)).isSameAs(details);
    }
}
