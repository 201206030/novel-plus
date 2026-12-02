package com.java2nb.novel.core.crawl;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * RegexExtractor 正则提取测试
 */
class RegexExtractorTest {

    private static final String HTML = "<h1>书名</h1><a href=\"/c/1.html\">一</a><a href=\"/c/2.html\">二</a>";

    @Test
    void 应提取每个匹配的捕获组() {
        List<String> values = new RegexExtractor(HTML).extractAll("<a href=\"(.*?)\">");
        assertEquals(2, values.size());
        assertEquals("/c/1.html", values.get(0));
        assertEquals("/c/2.html", values.get(1));
    }

    @Test
    void 无捕获组时应取整个匹配() {
        assertEquals("<h1>书名</h1>", new RegexExtractor(HTML).extractFirst("<h1>.*?</h1>"));
    }

    @Test
    void 不匹配时应返回空列表() {
        assertTrue(new RegexExtractor(HTML).extractAll("<h2>.*?</h2>").isEmpty());
    }

    @Test
    void 空规则应返回空列表() {
        RegexExtractor extractor = new RegexExtractor(HTML);
        assertTrue(extractor.extractAll(null).isEmpty());
        assertTrue(extractor.extractAll("  ").isEmpty());
    }

    @Test
    void 应支持二次正则截取() {
        List<String> ids = new RegexExtractor(HTML).extractAll("<a href=\"/c/(.*?)\\.html\">|(\\d+)");
        assertEquals(2, ids.size());
        assertEquals("1", ids.get(0));
        assertEquals("2", ids.get(1));
    }

    @Test
    void 应支持规则级regex前缀与替换后处理() {
        // 仅前缀
        assertEquals("书名", new RegexExtractor(HTML).extractFirst("regex:<h1>(.*?)</h1>"));
        // 前缀 + ##替换
        assertEquals("图名", new RegexExtractor(HTML).extractFirst("regex:<h1>(.*?)</h1>##书##图"));
    }
}
