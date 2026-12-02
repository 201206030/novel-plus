package com.java2nb.novel.core.booksource;

import com.java2nb.novel.core.crawl.RuleBean;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * BookSourceConvertResult 转换结果测试
 */
class BookSourceConvertResultTest {

    @Test
    void 状态枚举应包含三种取值() {
        assertEquals(3, BookSourceConvertResult.Status.values().length);
        assertEquals("OK", BookSourceConvertResult.Status.OK.name());
        assertEquals("PARTIAL", BookSourceConvertResult.Status.PARTIAL.name());
        assertEquals("FAILED", BookSourceConvertResult.Status.FAILED.name());
    }

    @Test
    void 仅FAILED不可导入() {
        BookSourceConvertResult result = new BookSourceConvertResult();
        assertTrue(result.isImportable());
        result.setStatus(BookSourceConvertResult.Status.OK);
        assertTrue(result.isImportable());
        result.setStatus(BookSourceConvertResult.Status.PARTIAL);
        assertTrue(result.isImportable());
        result.setStatus(BookSourceConvertResult.Status.FAILED);
        assertFalse(result.isImportable());
    }

    @Test
    void 警告错误与分类选项列表应默认可写() {
        BookSourceConvertResult result = new BookSourceConvertResult();
        assertTrue(result.getWarnings().isEmpty());
        assertTrue(result.getErrors().isEmpty());
        assertTrue(result.getExploreOptions().isEmpty());

        BookSourceConvertResult.ExploreOption option =
            new BookSourceConvertResult.ExploreOption("都市", "https://x/list/{page}");
        result.getWarnings().add("近似转换");
        result.getErrors().add("缺少目录规则");
        result.getExploreOptions().add(option);

        assertEquals(1, result.getWarnings().size());
        assertEquals(1, result.getErrors().size());
        assertSame(option, result.getExploreOptions().get(0));
        assertEquals("都市", option.getTitle());
        assertEquals("https://x/list/{page}", option.getUrl());
    }

    @Test
    void 规则字段应可往返设置() {
        BookSourceConvertResult result = new BookSourceConvertResult();
        RuleBean rule = new RuleBean();
        rule.setParseType("CSS");
        result.setSourceName("速读谷");
        result.setSourceUrl("https://www.sudugu.co");
        result.setRuleBean(rule);
        result.setCrawlRule("{\"parseType\":\"CSS\"}");

        assertEquals("速读谷", result.getSourceName());
        assertEquals("https://www.sudugu.co", result.getSourceUrl());
        assertSame(rule, result.getRuleBean());
        assertEquals("{\"parseType\":\"CSS\"}", result.getCrawlRule());
    }

    @Test
    void 失败时规则默认为空() {
        BookSourceConvertResult result = new BookSourceConvertResult();
        assertNull(result.getRuleBean());
        assertNull(result.getCrawlRule());
    }
}
