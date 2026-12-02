package com.java2nb.novel.core.crawl;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * CrawlParseType 枚举语义测试
 */
class CrawlParseTypeTest {

    @Test
    void 应包含四种解析方式() {
        assertEquals(4, CrawlParseType.values().length);
        assertEquals("REGEX", CrawlParseType.REGEX.name());
        assertEquals("CSS", CrawlParseType.CSS.name());
        assertEquals("XPATH", CrawlParseType.XPATH.name());
        assertEquals("JSONPATH", CrawlParseType.JSONPATH.name());
    }

    @Test
    void 空值应回退为正则() {
        assertEquals(CrawlParseType.REGEX, CrawlParseType.of(null));
        assertEquals(CrawlParseType.REGEX, CrawlParseType.of(""));
        assertEquals(CrawlParseType.REGEX, CrawlParseType.of("   "));
    }

    @Test
    void 合法值应忽略大小写与首尾空白() {
        assertEquals(CrawlParseType.CSS, CrawlParseType.of("css"));
        assertEquals(CrawlParseType.CSS, CrawlParseType.of(" CSS "));
        assertEquals(CrawlParseType.XPATH, CrawlParseType.of("xPath"));
        assertEquals(CrawlParseType.JSONPATH, CrawlParseType.of("jsonpath"));
        assertEquals(CrawlParseType.REGEX, CrawlParseType.of("Regex"));
    }

    @Test
    void 非法值应回退为正则() {
        assertEquals(CrawlParseType.REGEX, CrawlParseType.of("unknown"));
        // json 只是规则级前缀，不是枚举名
        assertEquals(CrawlParseType.REGEX, CrawlParseType.of("json"));
        assertEquals(CrawlParseType.REGEX, CrawlParseType.of("select"));
    }
}
