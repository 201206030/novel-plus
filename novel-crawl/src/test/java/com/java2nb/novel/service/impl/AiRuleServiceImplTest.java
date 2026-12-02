package com.java2nb.novel.service.impl;

import com.java2nb.novel.core.config.CrawlAiProperties;
import com.java2nb.novel.core.crawl.RuleExtractor;
import com.java2nb.novel.core.enums.ResponseStatus;
import com.java2nb.novel.core.utils.HttpUtil;
import io.github.xxyopen.web.exception.BusinessException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.MockedStatic;
import org.springframework.ai.chat.client.ChatClient;

import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;

/**
 * AiRuleServiceImpl 参数校验、限流与规则回放校验测试
 */
class AiRuleServiceImplTest {

    private CrawlAiProperties properties;
    private AiRuleServiceImpl service;

    @BeforeEach
    void setUp() {
        properties = new CrawlAiProperties();
        properties.setMinIntervalSeconds(0);
        service = new AiRuleServiceImpl(mock(ChatClient.class), properties);
    }

    private static BusinessException assertBusinessCode(ResponseStatus status, Runnable action) {
        BusinessException ex = assertThrows(BusinessException.class, action::run);
        assertEquals(status.getCode(), ex.getResultCode().getCode());
        return ex;
    }

    @Test
    void 列表地址为空或非法时应拒绝() {
        assertBusinessCode(ResponseStatus.AI_PARAMS_INVALID,
            () -> service.generateRules(null, null, null, null, null, null, "ip1"));
        assertBusinessCode(ResponseStatus.AI_PARAMS_INVALID,
            () -> service.generateRules("   ", null, null, null, null, null, "ip2"));
        assertBusinessCode(ResponseStatus.AI_PARAMS_INVALID,
            () -> service.generateRules("ftp://x.com", null, null, null, null, null, "ip3"));
    }

    @Test
    void 其他页面地址非法时应拒绝() {
        assertBusinessCode(ResponseStatus.AI_PARAMS_INVALID,
            () -> service.generateRules("https://x.com", "not-url", null, null, null, null, "ip4"));
        assertBusinessCode(ResponseStatus.AI_PARAMS_INVALID,
            () -> service.generateRules("https://x.com", null, "www.x.com", null, null, null, "ip5"));
    }

    @Test
    void 非法编码应拒绝() {
        assertBusinessCode(ResponseStatus.AI_PARAMS_INVALID,
            () -> service.generateRules("https://x.com", null, null, null, null, "bad-charset", "ip6"));
    }

    @Test
    void 所有页面均不可用时生成失败() {
        try (MockedStatic<HttpUtil> mocked = mockStatic(HttpUtil.class)) {
            mocked.when(() -> HttpUtil.getByHttpClientWithChrome(anyString(), anyString())).thenReturn(null);
            assertBusinessCode(ResponseStatus.AI_GEN_FAILED,
                () -> service.generateRules("https://x.com/list", null, null, null, null, null, "ip7"));
        }
    }

    @Test
    void 同一IP短时间内重复请求应被限流() {
        properties.setMinIntervalSeconds(60);
        try (MockedStatic<HttpUtil> mocked = mockStatic(HttpUtil.class)) {
            mocked.when(() -> HttpUtil.getByHttpClientWithChrome(anyString(), anyString())).thenReturn(null);
            assertBusinessCode(ResponseStatus.AI_GEN_FAILED,
                () -> service.generateRules("https://x.com/list", null, null, null, null, null, "1.2.3.4"));
            assertBusinessCode(ResponseStatus.AI_RATE_LIMIT,
                () -> service.generateRules("https://x.com/list", null, null, null, null, null, "1.2.3.4"));
        }
    }

    @Test
    void 日期应严格解析不允许容错或尾随字符() throws Exception {
        assertTrue(callBool("canParseDateTime", "2024-01-01", "yyyy-MM-dd"));
        assertFalse(callBool("canParseDateTime", "2024-02-30", "yyyy-MM-dd"));
        assertFalse(callBool("canParseDateTime", "2024-01-01x", "yyyy-MM-dd"));
        assertFalse(callBool("canParseDateTime", "", "yyyy-MM-dd"));
    }

    @Test
    void 相邻字段关键字与位置选择器应被识别() throws Exception {
        assertTrue(callBool("looksLikeNeighborField", "作者:张三"));
        assertTrue(callBool("looksLikeNeighborField", "分类玄幻"));
        assertTrue(callBool("looksLikeNeighborField", "a".repeat(31)));
        assertFalse(callBool("looksLikeNeighborField", "张三"));
        assertTrue(callBool("hasPositionSelector", "#list:eq(0)"));
        assertTrue(callBool("hasPositionSelector", "div:nth-child(2)"));
        assertFalse(callBool("hasPositionSelector", "#name"));
    }

    @Test
    void 回放校验应发现作者脏值状态不匹配与正常时间() throws Exception {
        String html = "<div><span id='a'>作者:张三</span><span id='s'>连载中</span>"
            + "<span id='t'>2024-01-01</span></div>";
        RuleExtractor extractor = RuleExtractor.create("CSS", html);
        Map<String, String> rules = new HashMap<>();
        rules.put("authorNamePatten", "#a");
        rules.put("statusPatten", "#s");
        rules.put("bookStatus0", "完结");
        rules.put("bookStatus1", "连载");
        rules.put("upadateTimePatten", "#t");
        rules.put("upadateTimeFormatPatten", "yyyy-MM-dd");
        List<String> issues = new ArrayList<>();

        Method method = AiRuleServiceImpl.class.getDeclaredMethod("checkDetailRules",
            Map.class, RuleExtractor.class, List.class);
        method.setAccessible(true);
        method.invoke(service, rules, extractor, issues);

        assertEquals(2, issues.size());
        assertTrue(issues.stream().anyMatch(i -> i.contains("authorNamePatten")));
        assertTrue(issues.stream().anyMatch(i -> i.contains("statusPatten")));
        assertFalse(issues.stream().anyMatch(i -> i.contains("upadateTimePatten")));
    }

    private boolean callBool(String methodName, String... args) throws Exception {
        Class<?>[] types = new Class<?>[args.length];
        java.util.Arrays.fill(types, String.class);
        Method method = AiRuleServiceImpl.class.getDeclaredMethod(methodName, types);
        method.setAccessible(true);
        return (Boolean) method.invoke(service, (Object[]) args);
    }
}
