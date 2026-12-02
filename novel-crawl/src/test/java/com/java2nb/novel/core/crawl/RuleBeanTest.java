package com.java2nb.novel.core.crawl;

import com.java2nb.novel.utils.Constants;
import org.junit.jupiter.api.Test;

import java.util.HashMap;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * RuleBean 默认值与分类规则解析测试
 */
class RuleBeanTest {

    @Test
    void 默认字符集与分类映射应已初始化() {
        RuleBean bean = new RuleBean();
        assertEquals(Constants.CRAWL_DEFAULT_CHARSET, bean.getCharset());
        assertNotNull(bean.getCatIdRule());
        assertTrue(bean.getCatIdRule().isEmpty());
    }

    @Test
    void 关键规则字段getter与setter应往返一致() {
        RuleBean bean = new RuleBean();
        bean.setParseType("CSS");
        bean.setBookDetailUrl("/book/{bookId}");
        bean.setBookNamePatten("#name");
        bean.setContentPatten("#content::html");
        bean.setIndexIdPatten(".list a::attr(href)");
        bean.setUrlPrefix("https://www.example.com");
        bean.setNextIndexUrlPatten("a:containsOwn(下页)::attr(href)");
        bean.setNextContentUrlPatten(".next::attr(href)");

        assertEquals("CSS", bean.getParseType());
        assertEquals("/book/{bookId}", bean.getBookDetailUrl());
        assertEquals("#name", bean.getBookNamePatten());
        assertEquals("#content::html", bean.getContentPatten());
        assertEquals(".list a::attr(href)", bean.getIndexIdPatten());
        assertEquals("https://www.example.com", bean.getUrlPrefix());
        assertEquals("a:containsOwn(下页)::attr(href)", bean.getNextIndexUrlPatten());
        assertEquals(".next::attr(href)", bean.getNextContentUrlPatten());
    }

    @Test
    void 未配置分类时应返回空列表() {
        RuleBean bean = new RuleBean();
        assertTrue(bean.getCatIdRuleValues(1).isEmpty());
        bean.getCatIdRule().put("catId1", "   ");
        assertTrue(bean.getCatIdRuleValues(1).isEmpty());
    }

    @Test
    void 分类映射为null时应返回空列表() {
        RuleBean bean = new RuleBean();
        bean.setCatIdRule(null);
        assertTrue(bean.getCatIdRuleValues(8).isEmpty());
    }

    @Test
    void 分类URL应按换行拆分并去除空白行() {
        RuleBean bean = new RuleBean();
        bean.setCatIdRule(new HashMap<>());
        bean.getCatIdRule().put("catId1", "  http://a.com/list/{page}  \r\n\n"
            + "http://b.com/x\n   \nhttp://c.com/y");

        List<String> values = bean.getCatIdRuleValues(1);
        assertEquals(3, values.size());
        assertEquals("http://a.com/list/{page}", values.get(0));
        assertEquals("http://b.com/x", values.get(1));
        assertEquals("http://c.com/y", values.get(2));
    }

    @Test
    void 不同分类应独立取值() {
        RuleBean bean = new RuleBean();
        bean.getCatIdRule().put("catId1", "http://a.com");
        bean.getCatIdRule().put("catId2", "http://b.com");
        assertEquals("http://a.com", bean.getCatIdRuleValues(1).get(0));
        assertEquals("http://b.com", bean.getCatIdRuleValues(2).get(0));
        assertTrue(bean.getCatIdRuleValues(3).isEmpty());
    }
}
