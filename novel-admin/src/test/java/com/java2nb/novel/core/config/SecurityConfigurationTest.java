package com.java2nb.novel.core.config;

import com.java2nb.novel.core.security.AdminAuthenticationProvider;
import com.java2nb.novel.core.security.AdminLoginUser;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.InsufficientAuthenticationException;
import org.springframework.security.authentication.ProviderManager;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * 后台安全配置单元测试。
 *
 * <p>覆盖：密码编码器（MD5 存储 + 兼容 bcrypt 校验）、认证管理器装配、模块权限映射表、
 * 未登录/越权时页面跳转与接口 JSON 响应分支。</p>
 */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class SecurityConfigurationTest {

    @Mock
    private AdminAuthenticationProvider adminAuthenticationProvider;

    private SecurityConfiguration config;

    @BeforeEach
    void setUp() {
        config = new SecurityConfiguration();
    }

    @Test
    @DisplayName("密码编码器以 MD5(32位) 存储，可直接校验明文")
    void passwordEncoderEncodesMd5() {
        PasswordEncoder encoder = config.passwordEncoder();

        String encoded = encoder.encode("admin123");
        assertThat(encoded).hasSize(32).matches("[0-9a-f]{32}");
        assertThat(encoder.matches("admin123", encoded)).isTrue();
        assertThat(encoder.matches("wrong", encoded)).isFalse();
        // 大小写不敏感
        assertThat(encoder.matches("admin123", encoded.toUpperCase())).isTrue();
    }

    @Test
    @DisplayName("兼容历史 bcrypt 口令校验")
    void passwordEncoderSupportsBcrypt() {
        PasswordEncoder encoder = config.passwordEncoder();
        String bcrypt = new BCryptPasswordEncoder().encode("admin123");
        assertThat(bcrypt).startsWith("$2");

        assertThat(encoder.matches("admin123", bcrypt)).isTrue();
        assertThat(encoder.matches("wrong", bcrypt)).isFalse();
    }

    @Test
    @DisplayName("空口令或空密文一律校验失败")
    void passwordEncoderRejectsBlank() {
        PasswordEncoder encoder = config.passwordEncoder();
        assertThat(encoder.matches(null, "abc")).isFalse();
        assertThat(encoder.matches("abc", null)).isFalse();
        assertThat(encoder.matches("abc", "")).isFalse();
    }

    @Test
    @DisplayName("认证管理器只装配自定义 Provider，不生成内存账号")
    void authenticationManagerWrapsProvider() {
        AuthenticationManager manager = config.authenticationManager(adminAuthenticationProvider);

        assertThat(manager).isInstanceOf(ProviderManager.class);
        assertThat(((ProviderManager) manager).getProviders()).containsExactly(adminAuthenticationProvider);
    }

    @Test
    @DisplayName("模块权限映射表覆盖全部后台业务模块")
    @SuppressWarnings("unchecked")
    void modulePermsMapping() {
        Map<String, String> perms = (Map<String, String>) ReflectionTestUtils.getField(config, "MODULE_PERMS");

        assertThat(perms).hasSize(10)
            .containsEntry("/book/**", "book:use")
            .containsEntry("/bookList/**", "bookList:use")
            .containsEntry("/comment/**", "comment:use")
            .containsEntry("/member/**", "member:use")
            .containsEntry("/message/**", "message:use")
            .containsEntry("/order/**", "order:use")
            .containsEntry("/author/**", "author:use")
            .containsEntry("/ai/**", "ai:use")
            .containsEntry("/news/**", "news:use")
            .containsEntry("/website/**", "website:use");
        assertThat(AdminLoginUser.SUPER_ADMIN_AUTHORITY).isEqualTo("ROLE_ADMIN");
    }

    @Test
    @DisplayName("ajax 请求与非 .html 路径判定为接口请求")
    void isApiRequest() {
        MockHttpServletRequest ajax = new MockHttpServletRequest("GET", "/book/list.html");
        ajax.addHeader("X-Requested-With", "XMLHttpRequest");
        assertThat((Boolean) ReflectionTestUtils.invokeMethod(config, "isApiRequest", ajax)).isTrue();

        assertThat((Boolean) ReflectionTestUtils.invokeMethod(config, "isApiRequest",
            new MockHttpServletRequest("GET", "/book/list"))).isTrue();
        assertThat((Boolean) ReflectionTestUtils.invokeMethod(config, "isApiRequest",
            new MockHttpServletRequest("GET", "/book/list.html"))).isFalse();
        assertThat((Boolean) ReflectionTestUtils.invokeMethod(config, "isApiRequest",
            new MockHttpServletRequest("GET", "/"))).isFalse();
        assertThat((Boolean) ReflectionTestUtils.invokeMethod(config, "isApiRequest",
            new MockHttpServletRequest("GET", ""))).isFalse();
    }

    @Test
    @DisplayName("未登录访问接口返回 401 + code=1001")
    void writeUnauthorizedForApi() throws Exception {
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/book/list");
        MockHttpServletResponse response = new MockHttpServletResponse();

        ReflectionTestUtils.invokeMethod(config, "writeUnauthorized", request, response,
            new InsufficientAuthenticationException("未登录"));

        assertThat(response.getStatus()).isEqualTo(401);
        assertThat(response.getContentType()).contains("application/json");
        assertThat(response.getContentAsString()).contains("\"code\":1001", "登录已失效");
    }

    @Test
    @DisplayName("未登录访问页面重定向到登录页")
    void writeUnauthorizedForPage() throws Exception {
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/index.html");
        MockHttpServletResponse response = new MockHttpServletResponse();

        ReflectionTestUtils.invokeMethod(config, "writeUnauthorized", request, response,
            new InsufficientAuthenticationException("未登录"));

        assertThat(response.getRedirectedUrl()).isEqualTo("/login.html");
    }

    @Test
    @DisplayName("越权访问接口返回 403 + code=9001")
    void writeAccessDeniedForApi() throws Exception {
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/sys/user/list");
        MockHttpServletResponse response = new MockHttpServletResponse();

        ReflectionTestUtils.invokeMethod(config, "writeAccessDenied", request, response,
            new org.springframework.security.access.AccessDeniedException("无权"));

        assertThat(response.getStatus()).isEqualTo(403);
        assertThat(response.getContentAsString()).contains("\"code\":9001", "无权执行");
    }

    @Test
    @DisplayName("越权访问页面重定向到登录页并带 denied 标记")
    void writeAccessDeniedForPage() throws Exception {
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/index.html");
        MockHttpServletResponse response = new MockHttpServletResponse();

        ReflectionTestUtils.invokeMethod(config, "writeAccessDenied", request, response,
            new org.springframework.security.access.AccessDeniedException("无权"));

        assertThat(response.getRedirectedUrl()).isEqualTo("/login.html?denied");
    }
}
