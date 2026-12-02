package com.java2nb.novel.core.security;

import org.junit.jupiter.api.Test;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/**
 * AdminLoginUser 单元测试：UserDetails 契约与额外字段（主键/显示名/超管标记）。
 */
class AdminLoginUserTest {

    @Test
    void 构造器应完整保留所有字段() {
        List<GrantedAuthority> authorities = new ArrayList<>(List.of(
                new SimpleGrantedAuthority("ROLE_EDITOR"),
                new SimpleGrantedAuthority("sys:user:list")));
        AdminLoginUser user = new AdminLoginUser(9L, "editor", "编辑甲", "hash", authorities, false);

        assertEquals(9L, user.getUserId());
        assertEquals("editor", user.getUsername());
        assertEquals("编辑甲", user.getDisplayName());
        assertEquals("hash", user.getPassword());
        assertSame(authorities, user.getAuthorities(), "权限集合应按引用保存，不做拷贝");
        assertFalse(user.isSuperAdmin());
    }

    @Test
    void 权限集合可为空且超管标记可独立设置() {
        AdminLoginUser user = new AdminLoginUser(1L, "admin", "超管", "hash", List.of(), true);

        assertTrue(user.getAuthorities().isEmpty());
        assertTrue(user.isSuperAdmin());
        assertEquals("ROLE_ADMIN", AdminLoginUser.SUPER_ADMIN_AUTHORITY);
    }

    @Test
    void 账号状态四个判定应全部为可用() {
        AdminLoginUser user = new AdminLoginUser(1L, "admin", "管理员", "hash", List.of(), true);

        assertTrue(user.isAccountNonExpired());
        assertTrue(user.isAccountNonLocked());
        assertTrue(user.isCredentialsNonExpired());
        assertTrue(user.isEnabled());

        Collection<? extends GrantedAuthority> authorities = user.getAuthorities();
        assertEquals(0, authorities.size());
    }
}
