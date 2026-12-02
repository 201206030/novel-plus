package com.java2nb.novel.core.crawl;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * XpathExtractor 提取测试
 */
class XpathExtractorTest {

    private static final String HTML = "<div class=\"book\"><h1 id=\"name\">书名</h1>"
        + "<a id=\"author\" href=\"/author/9.html\">作者</a>"
        + "<div id=\"con\">第一行<p>第二行</p></div></div>";

    @Test
    void 应按表达式取元素文本() {
        assertEquals("书名", new XpathExtractor(HTML).extractFirst("//h1[@id='name']"));
    }

    @Test
    void 应通过取值提示提取属性() {
        assertEquals("/author/9.html", new XpathExtractor(HTML).extractFirst("//a[@id='author']::attr(href)"));
    }

    @Test
    void text表达式返回的文本节点应取文本() {
        assertEquals("作者", new XpathExtractor(HTML).extractFirst("//a[@id='author']/text()"));
    }

    @Test
    void 应取内部HTML() {
        assertEquals("第一行<p>第二行</p>", new XpathExtractor(HTML).extractFirst("//div[@id='con']::html"));
    }

    @Test
    void 无匹配节点应返回空列表() {
        assertTrue(new XpathExtractor(HTML).extractAll("//span").isEmpty());
    }

    @Test
    void 应支持二次正则截取() {
        List<String> ids = new XpathExtractor(HTML).extractAll("//a[@id='author']::attr(href)|(\\d+)");
        assertEquals(1, ids.size());
        assertEquals("9", ids.get(0));
    }
}
