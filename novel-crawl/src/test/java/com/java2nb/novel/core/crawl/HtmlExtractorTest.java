package com.java2nb.novel.core.crawl;

import org.jsoup.nodes.Document;
import org.jsoup.nodes.Element;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;

/**
 * HtmlExtractor 公共取值逻辑测试（通过测试子类暴露 protected 方法）
 */
class HtmlExtractorTest {

    private static final String HTML = "<div id=\"x\" class=\"a b\" data-empty=\"  \">"
        + "直接文本<span>子文本</span></div>";

    static class TestHtmlExtractor extends HtmlExtractor {
        TestHtmlExtractor(String content) {
            super(content);
        }

        @Override
        protected List<String> doExtractAll(String expression) {
            return new ArrayList<>();
        }

        String value(Element element, String hint) {
            return valueOf(element, hint);
        }

        Document doc() {
            return document();
        }

        static void add(List<String> values, String value) {
            addIfNotBlank(values, value);
        }
    }

    @Test
    void document应懒加载并复用同一实例() {
        TestHtmlExtractor extractor = new TestHtmlExtractor(HTML);
        Document first = extractor.doc();
        assertSame(first, extractor.doc());
        assertFalse(first.outputSettings().prettyPrint());
    }

    @Test
    void 默认提示应取包含子孙的文本() {
        Element element = new TestHtmlExtractor(HTML).doc().selectFirst("#x");
        assertEquals("直接文本子文本", new TestHtmlExtractor(HTML).value(element, "text"));
    }

    @Test
    void ownText应只取直接文本() {
        Element element = new TestHtmlExtractor(HTML).doc().selectFirst("#x");
        assertEquals("直接文本", new TestHtmlExtractor(HTML).value(element, "ownText"));
    }

    @Test
    void html应取内部HTML原样() {
        Element element = new TestHtmlExtractor(HTML).doc().selectFirst("#x");
        assertEquals("直接文本<span>子文本</span>", new TestHtmlExtractor(HTML).value(element, "html"));
    }

    @Test
    void attr应取属性值并允许名称空白() {
        Element element = new TestHtmlExtractor(HTML).doc().selectFirst("#x");
        TestHtmlExtractor extractor = new TestHtmlExtractor(HTML);
        assertEquals("a b", extractor.value(element, "attr(class)"));
        assertEquals("x", extractor.value(element, "attr( id )"));
    }

    @Test
    void 空白值应返回空() {
        Element element = new TestHtmlExtractor(HTML).doc().selectFirst("#x");
        assertNull(new TestHtmlExtractor(HTML).value(element, "attr(data-empty)"));
        assertNull(new TestHtmlExtractor(HTML).value(element, "attr(not-exist)"));
    }

    @Test
    void addIfNotBlank应过滤空白值() {
        List<String> values = new ArrayList<>();
        TestHtmlExtractor.add(values, null);
        TestHtmlExtractor.add(values, "");
        TestHtmlExtractor.add(values, "   ");
        TestHtmlExtractor.add(values, " x ");
        assertEquals(1, values.size());
        assertEquals(" x ", values.get(0));
    }
}
