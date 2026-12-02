package com.java2nb.novel.core.utils;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/**
 * NameMaskUtil 单元测试：手机号识别与展示脱敏。
 */
class NameMaskUtilTest {

    @Test
    void isPhone_shouldAcceptValidMainlandNumbers() {
        assertTrue(NameMaskUtil.isPhone("13812345678"));
        assertTrue(NameMaskUtil.isPhone("19900000000"));
        assertTrue(NameMaskUtil.isPhone("13900000000"));
    }

    @Test
    void isPhone_shouldRejectInvalidNumbers() {
        assertFalse(NameMaskUtil.isPhone(null));
        assertFalse(NameMaskUtil.isPhone(""));
        assertFalse(NameMaskUtil.isPhone("   "));
        assertFalse(NameMaskUtil.isPhone("12812345678")); // 第二位 2 不合法
        assertFalse(NameMaskUtil.isPhone("1381234567"));  // 10 位
        assertFalse(NameMaskUtil.isPhone("138123456789")); // 12 位
        assertFalse(NameMaskUtil.isPhone("23812345678")); // 非 1 开头
        assertFalse(NameMaskUtil.isPhone("138 1234 5678"));
    }

    @Test
    void maskIfNeeded_shouldMaskMiddleFourDigits() {
        assertEquals("138****5678", NameMaskUtil.maskIfNeeded("13812345678"));
        assertEquals("199****0000", NameMaskUtil.maskIfNeeded("19900000000"));
    }

    @Test
    void maskIfNeeded_shouldReturnDefaultForBlank() {
        assertEquals("匿名用户", NameMaskUtil.maskIfNeeded(null));
        assertEquals("匿名用户", NameMaskUtil.maskIfNeeded(""));
        assertEquals("匿名用户", NameMaskUtil.maskIfNeeded("   "));
    }

    @Test
    void maskIfNeeded_shouldTrimAndKeepOtherNames() {
        assertEquals("书虫小明", NameMaskUtil.maskIfNeeded("  书虫小明  "));
        assertEquals("Alice", NameMaskUtil.maskIfNeeded("Alice"));
        assertEquals("12812345678", NameMaskUtil.maskIfNeeded("12812345678"));
    }
}
