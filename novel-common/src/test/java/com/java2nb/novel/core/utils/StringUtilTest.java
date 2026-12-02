package com.java2nb.novel.core.utils;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/**
 * StringUtil 单元测试：驼峰/下划线互转与字数统计。
 */
class StringUtilTest {

    @Test
    void underscoreName_shouldConvertCamelCase() {
        assertEquals("HELLO_WORLD", StringUtil.underscoreName("helloWorld"));
        assertEquals("HELLO_WORLD", StringUtil.underscoreName("HelloWorld"));
        assertEquals("USER_ID2", StringUtil.underscoreName("userId2"));
        // 源码对每个大写字符都加下划线（非标准驼峰转换行为）
        assertEquals("A_B_C", StringUtil.underscoreName("ABC"));
    }

    @Test
    void underscoreName_shouldHandleNullOrEmpty() {
        assertEquals("", StringUtil.underscoreName(null));
        assertEquals("", StringUtil.underscoreName(""));
    }

    @Test
    void camelName_shouldConvertUnderscoreName() {
        assertEquals("helloWorld", StringUtil.camelName("HELLO_WORLD"));
        assertEquals("userId2", StringUtil.camelName("USER_ID2"));
        assertEquals("userName", StringUtil.camelName("__USER__NAME__"));
        // 无下划线时仅首字母小写，其余保持原样
        assertEquals("nAME", StringUtil.camelName("NAME"));
    }

    @Test
    void camelName_shouldHandleNullOrEmpty() {
        assertEquals("", StringUtil.camelName(null));
        assertEquals("", StringUtil.camelName(""));
    }

    @Test
    void underscoreAndCamel_shouldBeInverse_forSimpleNames() {
        String original = "bookName";
        assertEquals(original, StringUtil.camelName(StringUtil.underscoreName(original)));
    }

    @Test
    void getChineseValidWord_shouldKeepOnlyChinese() {
        String str = "Welcome to China. 你好呀！中国人，我是1123号程序员，     来给你服务23天. Hello Word";
        // 只保留汉字：空白/标点/字母/数字全部清除
        assertEquals("你好呀中国人我是号程序员来给你服务天", StringUtil.getChineseValidWord(str));
        assertEquals("", StringUtil.getChineseValidWord("abc123!@#"));
        assertEquals("中文", StringUtil.getChineseValidWord("  中 文  "));
    }

    @Test
    void wordCountMethods_shouldCountCorrectly() {
        String str = "Hello world 你好 123";
        // \b\w+\b 会把纯数字串也当成"英文单词"
        assertEquals(3, StringUtil.getEnglishWordCount(str));
        assertEquals(2, StringUtil.getChineseWordCount(str));
        assertEquals(1, StringUtil.getNumberWordCount(str));
        assertEquals(6, StringUtil.getStrValidWordCount(str));
    }

    @Test
    void wordCountMethods_shouldReturnZeroForEmptyInput() {
        assertEquals(0, StringUtil.getEnglishWordCount(""));
        assertEquals(0, StringUtil.getChineseWordCount(""));
        assertEquals(0, StringUtil.getNumberWordCount(""));
        assertEquals(0, StringUtil.getStrValidWordCount(""));
    }
}
