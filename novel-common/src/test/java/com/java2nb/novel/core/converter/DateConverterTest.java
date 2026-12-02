package com.java2nb.novel.core.converter;

import org.junit.jupiter.api.Test;

import java.text.SimpleDateFormat;

import static org.junit.jupiter.api.Assertions.*;

/**
 * DateConverter 单元测试：表单日期字符串解析。
 */
class DateConverterTest {

    private final DateConverter converter = new DateConverter();

    private String format(java.util.Date date) {
        return new SimpleDateFormat("yyyy-MM-dd HH:mm:ss").format(date);
    }

    @Test
    void convert_shouldAcceptBlankAsNull() {
        assertNull(converter.convert(""));
        assertNull(converter.convert("   "));
    }

    @Test
    void convert_shouldParseYearMonth() {
        assertEquals("2024-05-01 00:00:00", format(converter.convert("2024-05")));
    }

    @Test
    void convert_shouldParseDate() {
        assertEquals("2024-05-20 00:00:00", format(converter.convert("2024-5-20")));
    }

    @Test
    void convert_shouldParseDateTimeWithoutSeconds() {
        assertEquals("2024-05-20 15:30:00", format(converter.convert("2024-05-20 15:30")));
    }

    @Test
    void convert_shouldParseDateTimeWithSeconds() {
        assertEquals("2024-05-20 15:30:45", format(converter.convert("2024-05-20 15:30:45")));
    }

    @Test
    void convert_shouldRejectInvalidFormat() {
        assertThrows(IllegalArgumentException.class, () -> converter.convert("2024/05/20"));
        assertThrows(IllegalArgumentException.class, () -> converter.convert("not-a-date"));
        assertThrows(IllegalArgumentException.class, () -> converter.convert("2024-05-20T15:30:45"));
    }
}
