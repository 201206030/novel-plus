package com.java2nb.novel.core.config;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.provisioning.InMemoryUserDetailsManager;

import java.lang.reflect.Field;

import static org.junit.jupiter.api.Assertions.*;

/**
 * SecurityConfiguration 单元测试：采集端后台使用内存管理员账号 + BCrypt 口令，
 * 验证密码编码器与管理员账号装载行为。
 */
class SecurityConfigurationTest {

    private SecurityConfiguration configuration;

    @BeforeEach
    void setUp() throws Exception {
        configuration = new SecurityConfiguration();
        setField("username", "admin");
        setField("password", "secret");
    }

    private void setField(String name, String value) throws Exception {
        Field field = SecurityConfiguration.class.getDeclaredField(name);
        field.setAccessible(true);
        field.set(configuration, value);
    }

    @Test
    void 密码编码器使用BCrypt且可校验原密码() {
        BCryptPasswordEncoder encoder = (BCryptPasswordEncoder) configuration.passwordEncoder();

        String encoded = encoder.encode("secret");

        assertNotEquals("secret", encoded);
        assertTrue(encoder.matches("secret", encoded));
        assertFalse(encoder.matches("wrong", encoded));
    }

    @Test
    void 管理员账号带ADMIN角色() {
        InMemoryUserDetailsManager manager = configuration.userDetailsService();

        UserDetails admin = manager.loadUserByUsername("admin");

        assertEquals("admin", admin.getUsername());
        assertTrue(admin.getAuthorities().stream()
            .anyMatch(a -> "ROLE_ADMIN".equals(a.getAuthority())));
    }

    @Test
    void 管理员口令以密文存储() {
        InMemoryUserDetailsManager manager = configuration.userDetailsService();

        UserDetails admin = manager.loadUserByUsername("admin");

        assertNotEquals("secret", admin.getPassword());
        assertTrue(new BCryptPasswordEncoder().matches("secret", admin.getPassword()));
    }

    @Test
    void 未知账号加载失败() {
        InMemoryUserDetailsManager manager = configuration.userDetailsService();

        assertThrows(org.springframework.security.core.userdetails.UsernameNotFoundException.class,
            () -> manager.loadUserByUsername("nobody"));
    }
}
