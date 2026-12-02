package com.java2nb.novel.core.booksource;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import org.junit.jupiter.api.Test;

import java.util.HashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * BookSourceBean 数据模型测试
 */
class BookSourceBeanTest {

    @Test
    void 关键字段getter与setter应往返一致() {
        BookSourceBean bean = new BookSourceBean();
        bean.setBookSourceName("速读谷");
        bean.setBookSourceUrl("https://www.sudugu.co");
        bean.setBookSourceGroup("小说");
        bean.setBookSourceComment("注释");
        bean.setExploreUrl("都市::/x/");
        bean.setSearchUrl("/search");
        bean.setHeader("{\"UA\":\"test\"}");
        bean.setLoginUrl("/login");
        bean.setEnabledCookieJar(true);
        bean.setEnabled(false);

        assertEquals("速读谷", bean.getBookSourceName());
        assertEquals("https://www.sudugu.co", bean.getBookSourceUrl());
        assertEquals("小说", bean.getBookSourceGroup());
        assertEquals("注释", bean.getBookSourceComment());
        assertEquals("都市::/x/", bean.getExploreUrl());
        assertEquals("/search", bean.getSearchUrl());
        assertEquals("{\"UA\":\"test\"}", bean.getHeader());
        assertEquals("/login", bean.getLoginUrl());
        assertTrue(bean.getEnabledCookieJar());
        assertFalse(bean.getEnabled());
    }

    @Test
    void 五类规则映射应可独立存取() {
        BookSourceBean bean = new BookSourceBean();
        Map<String, String> info = new HashMap<>();
        info.put("name", "h1");
        Map<String, String> search = new HashMap<>();
        search.put("bookList", ".list");
        Map<String, String> explore = new HashMap<>();
        explore.put("bookUrl", "a::attr(href)");
        Map<String, String> toc = new HashMap<>();
        toc.put("chapterList", "#list dd a");
        Map<String, String> content = new HashMap<>();
        content.put("content", "#content::html");

        bean.setRuleBookInfo(info);
        bean.setRuleSearch(search);
        bean.setRuleExplore(explore);
        bean.setRuleToc(toc);
        bean.setRuleContent(content);

        assertSame(info, bean.getRuleBookInfo());
        assertSame(search, bean.getRuleSearch());
        assertSame(explore, bean.getRuleExplore());
        assertSame(toc, bean.getRuleToc());
        assertSame(content, bean.getRuleContent());
        assertEquals("h1", bean.getRuleBookInfo().get("name"));
        assertEquals("#content::html", bean.getRuleContent().get("content"));
    }

    @Test
    void 应声明忽略未知JSON字段() {
        JsonIgnoreProperties annotation = BookSourceBean.class.getAnnotation(JsonIgnoreProperties.class);
        assertNotNull(annotation);
        assertTrue(annotation.ignoreUnknown());
    }
}
