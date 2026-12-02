package com.java2nb.novel.core.utils;

import com.java2nb.novel.core.config.HttpProxyProperties;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.http.client.HttpComponentsClientHttpRequestFactory;
import org.springframework.http.converter.StringHttpMessageConverter;
import org.springframework.web.client.RestTemplate;

import java.lang.reflect.Field;
import java.nio.charset.Charset;
import java.nio.charset.UnsupportedCharsetException;

import static org.junit.jupiter.api.Assertions.*;

/**
 * RestTemplates 单元测试：验证字符集设置、请求工厂类型及代理配置分支。
 */
class RestTemplatesTest {

    @AfterEach
    void resetProperties() throws Exception {
        Field field = RestTemplates.class.getDeclaredField("httpProxyProperties");
        field.setAccessible(true);
        field.set(null, null);
    }

    private static Charset stringConverterCharset(RestTemplate template) {
        return template.getMessageConverters().stream()
            .filter(StringHttpMessageConverter.class::isInstance)
            .map(c -> ((StringHttpMessageConverter) c).getDefaultCharset())
            .findFirst()
            .orElseThrow();
    }

    @Test
    @DisplayName("newInstance_使用默认UTF-8并构建HttpComponents请求工厂")
    void newInstance_shouldBuildTemplateWithUtf8() {
        RestTemplate template = RestTemplates.newInstance("UTF-8");

        assertNotNull(template);
        assertInstanceOf(HttpComponentsClientHttpRequestFactory.class, template.getRequestFactory());
        assertEquals(Charset.forName("UTF-8"), stringConverterCharset(template));
    }

    @Test
    @DisplayName("newInstance_按指定字符集设置String转换器")
    void newInstance_shouldApplyGivenCharset() {
        RestTemplate template = RestTemplates.newInstance("ISO-8859-1");

        assertEquals(Charset.forName("ISO-8859-1"), stringConverterCharset(template));
    }

    @Test
    @DisplayName("构造函数_将代理配置注入静态字段")
    void constructor_shouldStoreProxyProperties() throws Exception {
        HttpProxyProperties properties = new HttpProxyProperties();
        properties.setEnabled(true);
        properties.setIp("127.0.0.1");
        properties.setPort(8888);

        new RestTemplates(properties);

        Field field = RestTemplates.class.getDeclaredField("httpProxyProperties");
        field.setAccessible(true);
        assertSame(properties, field.get(null));
    }

    @Test
    @DisplayName("newInstance_开启代理且带认证时仍可构建模板")
    void newInstance_shouldWorkWithProxyAndCredentials() {
        HttpProxyProperties properties = new HttpProxyProperties();
        properties.setEnabled(true);
        properties.setIp("127.0.0.1");
        properties.setPort(8888);
        properties.setUsername("user");
        properties.setPassword("pwd");
        new RestTemplates(properties);

        RestTemplate template = RestTemplates.newInstance("UTF-8");
        assertNotNull(template);
        assertEquals(Charset.forName("UTF-8"), stringConverterCharset(template));
    }

    @Test
    @DisplayName("newInstance_代理关闭时不设置代理")
    void newInstance_shouldWorkWhenProxyDisabled() {
        HttpProxyProperties properties = new HttpProxyProperties();
        properties.setEnabled(false);
        properties.setIp("127.0.0.1");
        properties.setPort(8888);
        new RestTemplates(properties);

        assertNotNull(RestTemplates.newInstance("UTF-8"));
    }

    @Test
    @DisplayName("newInstance_非法字符集抛出异常")
    void newInstance_shouldRejectInvalidCharset() {
        assertThrows(UnsupportedCharsetException.class, () -> RestTemplates.newInstance("NOT_A_CHARSET"));
    }
}
