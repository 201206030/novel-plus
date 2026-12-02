package com.java2nb.novel.service;

import com.java2nb.novel.core.security.AdminLoginUser;
import com.java2nb.novel.core.security.AdminPasswordEncoder;
import com.java2nb.novel.mapper.AdminSysQueryMapper;
import com.java2nb.novel.vo.SysMenuVO;
import com.java2nb.novel.vo.SysUserVO;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

/**
 * AdminAuthService 单元测试：sys_user 认证、权限组装、当前用户与侧栏菜单生成。
 */
class AdminAuthServiceTest {

    private AdminSysQueryMapper mapper;
    private AdminAuthService service;

    @BeforeEach
    void setUp() {
        mapper = mock(AdminSysQueryMapper.class);
        service = new AdminAuthService(mapper);
        SecurityContextHolder.clearContext();
    }

    @AfterEach
    void tearDown() {
        SecurityContextHolder.clearContext();
    }

    private SysUserVO user(String username, String name, String rawPassword) {
        SysUserVO u = new SysUserVO();
        u.setUserId(3L);
        u.setUsername(username);
        u.setName(name);
        u.setPassword(new AdminPasswordEncoder().encode(rawPassword));
        return u;
    }

    @Test
    void 用户名为空应直接返回null且不查库() {
        assertNull(service.authenticate(null, "123456"));
        assertNull(service.authenticate("   ", "123456"));
        verifyNoInteractions(mapper);
    }

    @Test
    void 口令正确应组装角色与菜单权限并返回登录用户() {
        SysUserVO u = user("editor", "编辑甲", "123456");
        when(mapper.getAuthUserByUsername("editor")).thenReturn(u);
        when(mapper.listRoleSignsByUser(3L)).thenReturn(java.util.Arrays.asList("editor", " admin ", null));
        when(mapper.listPermsByUser(3L)).thenReturn(List.of("sys:book:list, sys:book:edit", "sys:user:list", " , "));

        AdminLoginUser result = service.authenticate(" editor ", "123456");

        assertNotNull(result);
        assertEquals(3L, result.getUserId());
        assertEquals("editor", result.getUsername());
        assertEquals("编辑甲", result.getDisplayName());
        assertEquals("ROLE_EDITOR", result.getAuthorities().stream().findFirst().orElseThrow().getAuthority());
        assertTrue(result.getAuthorities().contains(new SimpleGrantedAuthority("ROLE_ADMIN")));
        assertTrue(result.getAuthorities().contains(new SimpleGrantedAuthority(AdminLoginUser.SUPER_ADMIN_AUTHORITY)));
        assertTrue(result.getAuthorities().contains(new SimpleGrantedAuthority("sys:book:list")));
        assertTrue(result.getAuthorities().contains(new SimpleGrantedAuthority("sys:book:edit")));
        assertTrue(result.getAuthorities().contains(new SimpleGrantedAuthority("sys:user:list")));
        assertTrue(result.isSuperAdmin());
        verify(mapper).getAuthUserByUsername("editor");
    }

    @Test
    void 口令错误或用户不存在应返回null() {
        when(mapper.getAuthUserByUsername("editor")).thenReturn(user("editor", null, "123456"));
        assertNull(service.authenticate("editor", "wrong"));
        verify(mapper, never()).listRoleSignsByUser(anyLong()); // 未进入权限组装

        clearInvocations(mapper);
        when(mapper.getAuthUserByUsername("ghost")).thenReturn(null);
        assertNull(service.authenticate("ghost", "123456"));
        verify(mapper, never()).listRoleSignsByUser(anyLong());
    }

    @Test
    void 姓名为空时显示名应回退到用户名() {
        when(mapper.getAuthUserByUsername("editor")).thenReturn(user("editor", "", "123456"));
        when(mapper.listRoleSignsByUser(anyLong())).thenReturn(List.of());
        when(mapper.listPermsByUser(anyLong())).thenReturn(List.of());

        AdminLoginUser result = service.authenticate("editor", "123456");
        assertEquals("editor", result.getDisplayName());
        assertFalse(result.isSuperAdmin());
    }

    @Test
    void current应在已认证且主体为AdminLoginUser时返回用户() {
        AdminLoginUser loginUser = new AdminLoginUser(8L, "admin", "管理员", "hash", List.of(), true);
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(loginUser, null, loginUser.getAuthorities()));
        assertSame(loginUser, service.current());

        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken("other", "pwd"));
        assertNull(service.current());

        SecurityContextHolder.clearContext();
        assertNull(service.current());
    }

    @Test
    void 侧栏菜单超管应拿到全部目录与页面并跳过空分组() {
        AdminLoginUser admin = new AdminLoginUser(1L, "admin", "管理员", "hash", List.of(), true);
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(admin, null, admin.getAuthorities()));
        when(mapper.listMenus(null)).thenReturn(List.of(
                menu(10L, null, 0, ""),        // 目录
                menu(11L, 10L, 1, "/a.html"),  // 目录下页面
                menu(20L, null, 0, ""),        // 空目录，应被跳过
                menu(30L, null, 1, "/b.html"))); // 无目录父级的页面，平铺到末尾

        List<SysMenuVO> menus = service.currentSideMenus();

        assertEquals(List.of(10L, 11L, 30L), menus.stream().map(SysMenuVO::getMenuId).toList());
        verify(mapper, never()).menuIdsByUser(anyLong());
    }

    @Test
    void 侧栏菜单普通用户仅能看到被授权的页面() {
        AdminLoginUser editor = new AdminLoginUser(4L, "editor", "编辑", "hash", List.of(), false);
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(editor, null, editor.getAuthorities()));
        when(mapper.listMenus(null)).thenReturn(List.of(
                menu(10L, null, 0, ""), menu(11L, 10L, 1, "/a.html"),
                menu(12L, 10L, 1, "/b.html"), menu(30L, null, 1, "/c.html")));
        when(mapper.menuIdsByUser(4L)).thenReturn(List.of(12L));

        List<SysMenuVO> menus = service.currentSideMenus();

        assertEquals(List.of(10L, 12L), menus.stream().map(SysMenuVO::getMenuId).toList());
        verify(mapper).menuIdsByUser(4L);
    }

    @Test
    void 未登录或菜单为空时侧栏返回空列表() {
        assertTrue(service.currentSideMenus().isEmpty());
        verifyNoInteractions(mapper);

        AdminLoginUser admin = new AdminLoginUser(1L, "admin", "管理员", "hash", List.of(), true);
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(admin, null, admin.getAuthorities()));
        when(mapper.listMenus(null)).thenReturn(List.of());
        assertTrue(service.currentSideMenus().isEmpty());
    }

    private SysMenuVO menu(Long id, Long parentId, Integer type, String url) {
        SysMenuVO m = new SysMenuVO();
        m.setMenuId(id);
        m.setParentId(parentId);
        m.setType(type);
        m.setUrl(url);
        return m;
    }
}
