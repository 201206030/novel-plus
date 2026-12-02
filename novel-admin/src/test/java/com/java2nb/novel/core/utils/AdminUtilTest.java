package com.java2nb.novel.core.utils;

import io.github.xxyopen.web.exception.BusinessException;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/**
 * AdminUtil 单元测试：业务异常构造、ID 串解析与 like 参数构造。
 */
class AdminUtilTest {

    @Test
    void biz_shouldBuildExceptionWithCode9001AndMessage() {
        BusinessException ex = AdminUtil.biz("自定义错误");
        assertNotNull(ex);
        assertNotNull(ex.getResultCode());
        assertEquals(9001, ex.getResultCode().getCode());
        assertEquals("自定义错误", ex.getResultCode().getMsg());
    }

    @Test
    void parseIds_shouldParseCommaSeparatedIds() {
        assertEquals(List.of(1L, 2L, 3L), AdminUtil.parseIds("1,2,3"));
        assertEquals(List.of(10L, 20L), AdminUtil.parseIds(" 10 , 20 "));
        assertEquals(List.of(7L), AdminUtil.parseIds("7,,,"));
    }

    @Test
    void parseIds_shouldReturnEmptyForBlankInput() {
        assertTrue(AdminUtil.parseIds(null).isEmpty());
        assertTrue(AdminUtil.parseIds("").isEmpty());
        assertTrue(AdminUtil.parseIds("   ").isEmpty());
    }

    @Test
    void parseIds_shouldThrowForNonNumericId() {
        assertThrows(NumberFormatException.class, () -> AdminUtil.parseIds("1,abc,3"));
    }

    @Test
    void like_shouldWrapKeywordWithPercent() {
        assertEquals("%小说%", AdminUtil.like("小说"));
        assertEquals("%abc%", AdminUtil.like("  abc  "));
    }

    @Test
    void like_shouldReturnNullForBlank() {
        assertNull(AdminUtil.like(null));
        assertNull(AdminUtil.like(""));
        assertNull(AdminUtil.like("   "));
    }
}
