package com.java2nb.novel.core.security;

import com.java2nb.novel.service.AdminAuthService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.TestingAuthenticationToken;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

/**
 * AdminAuthenticationProvider 单元测试：委托 AdminAuthService 校验 sys_user 凭据，
 * 成功封装为已认证 Token，失败抛 BadCredentialsException。
 */
class AdminAuthenticationProviderTest {

    private AdminAuthService adminAuthService;
    private AdminAuthenticationProvider provider;

    @BeforeEach
    void setUp() {
        adminAuthService = mock(AdminAuthService.class);
        provider = new AdminAuthenticationProvider(adminAuthService);
    }

    private AdminLoginUser user(boolean superAdmin) {
        List<GrantedAuthority> authorities = List.of(
                new SimpleGrantedAuthority("ROLE_EDITOR"),
                new SimpleGrantedAuthority("sys:user:list"));
        return new AdminLoginUser(1L, "admin", "管理员", "hash", authorities, superAdmin);
    }

    @Test
    void 认证成功应返回已认证Token且主体为登录用户() {
        AdminLoginUser loginUser = user(true);
        when(adminAuthService.authenticate("admin", "123456")).thenReturn(loginUser);

        Authentication result = provider.authenticate(
                new UsernamePasswordAuthenticationToken("admin", "123456"));

        assertInstanceOf(UsernamePasswordAuthenticationToken.class, result);
        assertSame(loginUser, result.getPrincipal());
        assertNull(result.getCredentials(), "认证成功后不应保留明文口令");
        assertTrue(result.isAuthenticated());
        assertEquals(loginUser.getAuthorities(), result.getAuthorities());
        verify(adminAuthService).authenticate("admin", "123456");
    }

    @Test
    void 凭据错误应抛BadCredentialsException且消息固定() {
        when(adminAuthService.authenticate("admin", "wrong")).thenReturn(null);

        BadCredentialsException ex = assertThrows(BadCredentialsException.class,
                () -> provider.authenticate(new UsernamePasswordAuthenticationToken("admin", "wrong")));

        assertEquals("用户名或密码错误", ex.getMessage());
        verify(adminAuthService).authenticate("admin", "wrong");
    }

    @Test
    void 空口令应原样以null传给AdminAuthService() {
        when(adminAuthService.authenticate("admin", null)).thenReturn(null);

        assertThrows(BadCredentialsException.class,
                () -> provider.authenticate(new UsernamePasswordAuthenticationToken("admin", null)));

        verify(adminAuthService).authenticate("admin", null);
    }

    @Test
    void 应只支持用户名密码Token类型() {
        assertTrue(provider.supports(UsernamePasswordAuthenticationToken.class));
        assertFalse(provider.supports(TestingAuthenticationToken.class));
        assertFalse(provider.supports(Object.class));
    }
}
