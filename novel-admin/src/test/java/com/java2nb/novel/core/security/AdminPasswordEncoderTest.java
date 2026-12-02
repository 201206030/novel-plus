package com.java2nb.novel.core.security;

import org.junit.jupiter.api.Test;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

import static org.junit.jupiter.api.Assertions.*;

/**
 * AdminPasswordEncoder 单元测试：MD5 主存储 + bcrypt 历史兼容。
 */
class AdminPasswordEncoderTest {

    private final AdminPasswordEncoder encoder = new AdminPasswordEncoder();

    @Test
    void encode_shouldProduceMd5HexOf32Chars() {
        String encoded = encoder.encode("admin123");
        assertEquals(32, encoded.length());
        assertTrue(encoded.matches("[0-9a-f]{32}"));
        // MD5("admin123") 已知值
        assertEquals("0192023a7bbd73250516f069df18b500", encoded);
    }

    @Test
    void matches_shouldAcceptCorrectMd5Password() {
        String encoded = encoder.encode("admin123");
        assertTrue(encoder.matches("admin123", encoded));
        assertTrue(encoder.matches("admin123", encoded.toUpperCase()), "比对应大小写不敏感");
    }

    @Test
    void matches_shouldRejectWrongPassword() {
        String encoded = encoder.encode("admin123");
        assertFalse(encoder.matches("wrong", encoded));
    }

    @Test
    void matches_shouldAcceptLegacyBcryptHash() {
        String bcryptHash = new BCryptPasswordEncoder().encode("legacy-pass");
        assertTrue(bcryptHash.startsWith("$2"));
        assertTrue(encoder.matches("legacy-pass", bcryptHash));
        assertFalse(encoder.matches("wrong", bcryptHash));
    }

    @Test
    void matches_shouldRejectNullAndEmptyInputs() {
        String encoded = encoder.encode("admin123");
        assertFalse(encoder.matches(null, encoded));
        assertFalse(encoder.matches("admin123", null));
        assertFalse(encoder.matches("admin123", ""));
    }

    @Test
    void encodedPassword_shouldBeStableAcrossInstances() {
        assertEquals(new AdminPasswordEncoder().encode("same"), encoder.encode("same"));
    }
}
