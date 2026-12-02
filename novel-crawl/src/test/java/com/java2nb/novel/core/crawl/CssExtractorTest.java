package com.java2nb.novel.core.crawl;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * CssExtractor 选择器提取测试
 */
class CssExtractorTest {

    private static final String HTML = "<div class=\"book\"><h1 id=\"name\"> 书名 </h1>"
        + "<a class=\"author\" href=\"/author/12.html\">作者</a>"
        + "<div id=\"con\">第一行<p>第二行</p></div></div>"
        + "<ul id=\"list\"><li><a href=\"/c/1.html\">第一章</a></li>"
        + "<li><a href=\"/c/2.html\">第二章</a></li></ul>";

    @Test
    void 默认应提取元素文本并去除空白() {
        assertEquals("书名", new CssExtractor(HTML).extractFirst("#name"));
    }

    @Test
    void 应提取属性值() {
        assertEquals("/author/12.html", new CssExtractor(HTML).extractFirst("a.author::attr(href)"));
    }

    @Test
    void 应提取内部HTML且不注入美化换行() {
        String html = new CssExtractor(HTML).extractFirst("#con::html");
        assertEquals("第一行<p>第二行</p>", html);
    }

    @Test
    void ownText应只取直接文本() {
        assertEquals("第一行", new CssExtractor(HTML).extractFirst("#con::ownText"));
    }

    @Test
    void 应支持二次正则截取() {
        List<String> ids = new CssExtractor(HTML).extractAll("#list a::attr(href)|/(\\d+)\\.html");
        assertEquals(2, ids.size());
        assertEquals("1", ids.get(0));
        assertEquals("2", ids.get(1));
    }

    @Test
    void eq应按第n个匹配元素语义取值() {
        CssExtractor extractor = new CssExtractor(HTML);
        assertEquals("第二章", extractor.extractFirst("#list li:eq(1) a"));
        assertNull(extractor.extractFirst("#list li:eq(9) a"));
    }

    @Test
    void 无匹配时应返回空列表() {
        assertTrue(new CssExtractor(HTML).extractAll(".not-exist").isEmpty());
    }

    @Test
    void 负索引eq当前会退化为不过滤() {
        // 当前行为：:eq(-1) 的 index=-1 被当作“无索引”，返回全部匹配而非最后一个
        List<String> values = new CssExtractor(HTML).extractAll("#list li:eq(-1) a::text");
        assertEquals(2, values.size());
        assertEquals("第一章", values.get(0));
    }
}
