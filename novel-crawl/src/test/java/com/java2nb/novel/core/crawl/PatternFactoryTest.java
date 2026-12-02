package com.java2nb.novel.core.crawl;

import org.junit.jupiter.api.Test;

import java.util.regex.Pattern;
import java.util.regex.PatternSyntaxException;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * PatternFactory 正则预编译与缓存测试
 */
class PatternFactoryTest {

    @Test
    void 编译出的正则应能正确匹配() {
        Pattern pattern = PatternFactory.getPattern("<h1>(.*?)</h1>");
        assertNotNull(pattern);
        java.util.regex.Matcher matcher = pattern.matcher("<h1>书名</h1>");
        assertTrue(matcher.find());
        assertEquals("书名", matcher.group(1));
    }

    @Test
    void 相同正则应复用缓存实例() {
        String regex = "缓存测试\\d+";
        assertSame(PatternFactory.getPattern(regex), PatternFactory.getPattern(regex));
    }

    @Test
    void 不同正则应返回不同实例() {
        assertNotSame(PatternFactory.getPattern("abc"), PatternFactory.getPattern("abd"));
    }

    @Test
    void 非法正则应抛出语法异常() {
        assertThrows(PatternSyntaxException.class, () -> PatternFactory.getPattern("["));
    }
}
