package com.java2nb.novel.core.ai;

import io.github.xxyopen.web.exception.BusinessException;
import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

/**
 * AiRuleUtil 单元测试：规则 JSON 白名单过滤、占位符规范化与 HTML 清洗。
 */
class AiRuleUtilTest {

    @Test
    void parseRules_shouldParsePureJson() {
        String raw = "{\"bookListUrl\":\"http://x/list/{page}\",\"bookNamePatten\":\"<h1>(.*?)</h1>\"}";
        Map<String, String> rules = AiRuleUtil.parseRules(raw);
        assertEquals("http://x/list/{page}", rules.get("bookListUrl"));
        assertEquals("<h1>(.*?)</h1>", rules.get("bookNamePatten"));
        assertEquals(2, rules.size());
    }

    @Test
    void parseRules_shouldStripCodeFenceAndNoisyText() {
        String raw = "好的，规则如下：\n```json\n{\"bookNamePatten\":\"<h2>(.*?)</h2>\"}\n```\n以上。";
        Map<String, String> rules = AiRuleUtil.parseRules(raw);
        assertEquals("<h2>(.*?)</h2>", rules.get("bookNamePatten"));
    }

    @Test
    void parseRules_shouldFilterNonWhitelistedKeys() {
        String raw = "{\"bookNamePatten\":\"ok\",\"evilField\":\"drop\",\"parseType\":\"xpath\"}";
        Map<String, String> rules = AiRuleUtil.parseRules(raw);
        assertEquals(1, rules.size());
        assertEquals("ok", rules.get("bookNamePatten"));
        assertFalse(rules.containsKey("evilField"));
        assertFalse(rules.containsKey("parseType"));
    }

    @Test
    void parseRules_shouldCanonicalizeNumberedPlaceholdersInUrlTemplates() {
        String raw = "{\"bookDetailUrl\":\"http://x/{bookId1}/p/{page2}\","
            + "\"bookNamePatten\":\"{bookId1}\"}";
        Map<String, String> rules = AiRuleUtil.parseRules(raw);
        assertEquals("http://x/{bookId}/p/{page}", rules.get("bookDetailUrl"));
        // 非 URL 模板字段不做替换
        assertEquals("{bookId1}", rules.get("bookNamePatten"));
    }

    @Test
    void parseRules_shouldTrimValuesAndDropEmptyOnes() {
        String raw = "{\"bookNamePatten\":\"  <h1>x</h1>  \",\"authorNamePatten\":\"   \"}";
        Map<String, String> rules = AiRuleUtil.parseRules(raw);
        assertEquals("<h1>x</h1>", rules.get("bookNamePatten"));
        assertFalse(rules.containsKey("authorNamePatten"));
    }

    @Test
    void parseRules_shouldThrowOnInvalidInputs() {
        assertThrows(BusinessException.class, () -> AiRuleUtil.parseRules(null));
        assertThrows(BusinessException.class, () -> AiRuleUtil.parseRules(""));
        assertThrows(BusinessException.class, () -> AiRuleUtil.parseRules("不是JSON"));
        assertThrows(BusinessException.class, () -> AiRuleUtil.parseRules("{}"));
        assertThrows(BusinessException.class, () -> AiRuleUtil.parseRules("{\"evil\":\"x\"}"));
    }

    @Test
    void parseRules_shouldTruncateOverlongFieldValue() {
        String longValue = "a".repeat(2500);
        String raw = "{\"bookNamePatten\":\"" + longValue + "\"}";
        Map<String, String> rules = AiRuleUtil.parseRules(raw);
        assertEquals(2000, rules.get("bookNamePatten").length());
    }

    @Test
    void cleanHtml_shouldRemoveScriptStyleAndComments() {
        String html = "<html><head><style>.a{color:red}</style></head>"
            + "<body><!-- 注释 --><div>正文</div><script>alert(1)</script></body></html>";
        String cleaned = AiRuleUtil.cleanHtml(html, 10000);
        assertFalse(cleaned.contains("alert"));
        assertFalse(cleaned.contains("color:red"));
        assertFalse(cleaned.contains("注释"));
        assertTrue(cleaned.contains("<div>正文</div>"));
    }

    @Test
    void cleanHtml_shouldReturnEmptyForNullOrEmpty() {
        assertEquals("", AiRuleUtil.cleanHtml(null, 100));
        assertEquals("", AiRuleUtil.cleanHtml("", 100));
    }

    @Test
    void cleanHtml_shouldTruncateWithMarker() {
        String html = "<div>" + "x".repeat(500) + "</div>";
        String cleaned = AiRuleUtil.cleanHtml(html, 10);
        assertTrue(cleaned.startsWith("<div>xxxxx"));
        assertTrue(cleaned.endsWith("……（HTML 已截断）"));
    }

    @Test
    void allowedRuleKeys_shouldContainCoreFields() {
        assertTrue(AiRuleUtil.ALLOWED_RULE_KEYS.contains("bookListUrl"));
        assertTrue(AiRuleUtil.ALLOWED_RULE_KEYS.contains("bookNamePatten"));
        assertTrue(AiRuleUtil.ALLOWED_RULE_KEYS.contains("contentPatten"));
        assertFalse(AiRuleUtil.ALLOWED_RULE_KEYS.contains("parseType"));
        assertFalse(AiRuleUtil.ALLOWED_RULE_KEYS.contains("catIdRule"));
    }
}
