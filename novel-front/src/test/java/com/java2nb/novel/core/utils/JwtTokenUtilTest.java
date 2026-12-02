package com.java2nb.novel.core.utils;

import com.java2nb.novel.core.bean.UserDetails;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Field;

import static org.junit.jupiter.api.Assertions.*;

/**
 * JwtTokenUtil 单元测试：生成、解析、校验、刷新（不依赖 Spring 容器）。
 */
class JwtTokenUtilTest {

    private JwtTokenUtil jwtTokenUtil;

    @BeforeEach
    void setUp() throws Exception {
        jwtTokenUtil = new JwtTokenUtil();
        setField("secret", "unit-test-secret-key-for-jwt-hs512-must-be-long-enough-1234567890");
        setField("expiration", 3600L); // 1 小时
    }

    private void setField(String name, Object value) throws Exception {
        Field field = JwtTokenUtil.class.getDeclaredField(name);
        field.setAccessible(true);
        field.set(jwtTokenUtil, value);
    }

    private UserDetails user() {
        UserDetails user = new UserDetails();
        user.setId(42L);
        user.setUsername("reader42");
        user.setNickName("书虫42");
        return user;
    }

    @Test
    void generateAndParse_shouldRoundTripUserDetails() {
        String token = jwtTokenUtil.generateToken(user());
        assertNotNull(token);
        assertTrue(token.split("\\.").length == 3);

        UserDetails parsed = jwtTokenUtil.getUserDetailsFromToken(token);
        assertNotNull(parsed);
        assertEquals(42L, parsed.getId());
        assertEquals("reader42", parsed.getUsername());
        assertEquals("书虫42", parsed.getNickName());
    }

    @Test
    void canRefresh_shouldBeTrueForFreshToken() {
        String token = jwtTokenUtil.generateToken(user());
        assertTrue(jwtTokenUtil.canRefresh(token));
    }

    @Test
    void refreshToken_shouldKeepUserDetails() {
        String original = jwtTokenUtil.generateToken(user());
        String refreshed = jwtTokenUtil.refreshToken(original);
        assertNotNull(refreshed);
        assertEquals("reader42", jwtTokenUtil.getUserDetailsFromToken(refreshed).getUsername());
    }

    @Test
    void getUserDetailsFromToken_shouldReturnNullForInvalidToken() {
        assertNull(jwtTokenUtil.getUserDetailsFromToken("not-a-jwt"));
        assertNull(jwtTokenUtil.getUserDetailsFromToken(""));
        assertNull(jwtTokenUtil.getUserDetailsFromToken(null));
    }

    @Test
    void canRefresh_shouldBeFalseForInvalidToken() {
        assertFalse(jwtTokenUtil.canRefresh("invalid"));
    }

    @Test
    void expiredToken_shouldNotBeParsedOrRefreshed() throws Exception {
        setField("expiration", -1L); // 已过期
        String expired = jwtTokenUtil.generateToken(user());
        assertNull(jwtTokenUtil.getUserDetailsFromToken(expired));
        assertFalse(jwtTokenUtil.canRefresh(expired));
    }

    @Test
    void tokenWithWrongSecret_shouldBeRejected() {
        String token = jwtTokenUtil.generateToken(user());
        JwtTokenUtil other = new JwtTokenUtil();
        try {
            Field secret = JwtTokenUtil.class.getDeclaredField("secret");
            secret.setAccessible(true);
            secret.set(other, "completely-different-secret-key-1234567890-abcdef");
            Field expiration = JwtTokenUtil.class.getDeclaredField("expiration");
            expiration.setAccessible(true);
            expiration.set(other, 3600L);
        } catch (Exception e) {
            fail(e);
        }
        assertNull(other.getUserDetailsFromToken(token));
    }
}
