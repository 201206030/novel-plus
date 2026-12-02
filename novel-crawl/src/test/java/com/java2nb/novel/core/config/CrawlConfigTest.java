package com.java2nb.novel.core.config;

import org.junit.jupiter.api.Test;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.http.client.ClientHttpRequestFactory;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.web.client.RestClient;

import java.time.Duration;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/**
 * 配置属性默认值与 AiConfig Bean 构建测试
 */
class CrawlConfigTest {

    @Test
    void AI属性应有合理默认值() {
        CrawlAiProperties properties = new CrawlAiProperties();
        assertEquals(120, properties.getTimeoutSeconds());
        assertEquals(24000, properties.getMaxHtmlChars());
        assertEquals(5, properties.getMinIntervalSeconds());
    }

    @Test
    void AI属性应支持覆盖() {
        CrawlAiProperties properties = new CrawlAiProperties();
        properties.setTimeoutSeconds(30);
        properties.setMaxHtmlChars(1000);
        properties.setMinIntervalSeconds(10);
        assertEquals(30, properties.getTimeoutSeconds());
        assertEquals(1000, properties.getMaxHtmlChars());
        assertEquals(10, properties.getMinIntervalSeconds());
    }

    @Test
    void 磁盘监控属性应支持getter与setter往返() {
        DiskMonitorProperties properties = new DiskMonitorProperties();
        assertFalse(properties.isEnabled());
        assertEquals(0, properties.getIntervalMinutes());
        assertEquals(0.0, properties.getWarningThreshold());
        assertNull(properties.getRecipients());

        properties.setEnabled(true);
        properties.setIntervalMinutes(10);
        properties.setWarningThreshold(80.0);
        properties.setSevereThreshold(90.0);
        properties.setCriticalThreshold(95.0);
        List<String> recipients = List.of("a@x.com", "b@x.com");
        properties.setRecipients(recipients);

        assertTrue(properties.isEnabled());
        assertEquals(10, properties.getIntervalMinutes());
        assertEquals(80.0, properties.getWarningThreshold());
        assertEquals(90.0, properties.getSevereThreshold());
        assertEquals(95.0, properties.getCriticalThreshold());
        assertSame(recipients, properties.getRecipients());
    }

    @Test
    void restClientBuilder应使用可配置的读取超时() {
        CrawlAiProperties properties = new CrawlAiProperties();
        properties.setTimeoutSeconds(30);
        AiConfig config = new AiConfig(properties);

        RestClient client = config.restClientBuilder().build();
        assertNotNull(client);
        ClientHttpRequestFactory factory =
            (ClientHttpRequestFactory) ReflectionTestUtils.getField(client, "clientRequestFactory");
        assertInstanceOf(SimpleClientHttpRequestFactory.class, factory);
        assertEquals(5000, toMillis(ReflectionTestUtils.getField(factory, "connectTimeout")));
        assertEquals(30000, toMillis(ReflectionTestUtils.getField(factory, "readTimeout")));
    }

    @Test
    void chatClient应委托给构建器() {
        AiConfig config = new AiConfig(new CrawlAiProperties());
        ChatClient.Builder builder = mock(ChatClient.Builder.class);
        ChatClient chatClient = mock(ChatClient.class);
        when(builder.build()).thenReturn(chatClient);

        assertSame(chatClient, config.chatClient(builder));
    }

    private static long toMillis(Object timeout) {
        if (timeout instanceof Duration duration) {
            return duration.toMillis();
        }
        return ((Number) timeout).longValue();
    }
}
