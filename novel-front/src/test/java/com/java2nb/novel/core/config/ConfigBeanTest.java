package com.java2nb.novel.core.config;

import com.java2nb.novel.core.filter.NovelFilter;
import com.java2nb.novel.core.filter.XssFilter;
import jakarta.servlet.DispatcherType;
import org.junit.jupiter.api.Test;
import org.lionsoul.ip2region.xdb.Searcher;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.web.server.ErrorPage;
import org.springframework.boot.web.server.ErrorPageRegistry;
import org.springframework.boot.web.servlet.FilterRegistrationBean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.EnableMBeanExport;
import org.springframework.context.annotation.Profile;
import org.springframework.http.HttpStatus;
import org.springframework.web.client.RestClient;

import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

/**
 * 配置行为类单元测试：错误页注册、搜索器创建、Ai Bean、过滤器注册、JWT 密钥校验。
 */
class ConfigBeanTest {

    @Test
    void 错误页配置应仅注册404页面() {
        ErrorPageRegistry registry = mock(ErrorPageRegistry.class);
        List<ErrorPage> captured = new ArrayList<>();
        doAnswer(invocation -> {
            for (Object arg : invocation.getArguments()) {
                captured.add((ErrorPage) arg);
            }
            return null;
        }).when(registry).addErrorPages(any(ErrorPage[].class));

        new ErrorPageConfig().registerErrorPages(registry);

        assertEquals(1, captured.size(), "源码当前只注册 404 错误页");
        assertEquals(HttpStatus.NOT_FOUND, captured.get(0).getStatus());
        assertEquals("/404.html", captured.get(0).getPath());
        verify(registry).addErrorPages(any(ErrorPage[].class));
    }

    @Test
    void Fdfs配置应带配置类与MBean导出注解且可实例化() {
        assertNotNull(new FdfsConfig());
        assertNotNull(FdfsConfig.class.getAnnotation(Configuration.class));
        assertNotNull(FdfsConfig.class.getAnnotation(EnableMBeanExport.class));
    }

    @Test
    void IP定位配置应创建基于内存的可用搜索器() throws Exception {
        IpLocationConfig config = new IpLocationConfig();
        Searcher searcher = config.searcher();
        assertNotNull(searcher);
        try {
            assertDoesNotThrow(() -> searcher.search("8.8.8.8"));
        } finally {
            searcher.close();
        }
    }

    @Test
    void AI配置应创建带超时的RestClientBuilder并构建ChatClient() {
        AiConfig config = new AiConfig();
        RestClient.Builder builder = config.restClientBuilder();
        assertNotNull(builder);
        assertNotNull(builder.build());

        ChatClient.Builder chatBuilder = mock(ChatClient.Builder.class);
        ChatClient chatClient = mock(ChatClient.class);
        when(chatBuilder.build()).thenReturn(chatClient);

        assertSame(chatClient, config.chatClient(chatBuilder));
        verify(chatBuilder).build();
    }

    @Test
    void 过滤器配置应正确注册核心过滤器() throws Exception {
        FilterConfig config = new FilterConfig();
        setField(config, "picSavePath", "/tmp/pic");
        setField(config, "enabled", "true");
        setField(config, "excludes", "/api/health,/actuator");
        setField(config, "urlPatterns", "/*,/book/*");

        FilterRegistrationBean<NovelFilter> registration = config.filterRegister();

        assertNotNull(registration);
        assertTrue(registration.getFilter() instanceof NovelFilter);
        assertTrue(registration.getUrlPatterns().contains("/*"));
        assertEquals("/tmp/pic", registration.getInitParameters().get("picSavePath"));
    }

    @Test
    void 过滤器配置应正确注册XSS过滤器() throws Exception {
        FilterConfig config = new FilterConfig();
        setField(config, "picSavePath", "/tmp/pic");
        setField(config, "enabled", "true");
        setField(config, "excludes", "/api/health,/actuator");
        setField(config, "urlPatterns", "/*,/book/*");

        FilterRegistrationBean<XssFilter> registration = config.xssFilterRegistration();

        assertNotNull(registration);
        assertTrue(registration.getFilter() instanceof XssFilter);
        assertTrue(registration.determineDispatcherTypes().contains(DispatcherType.REQUEST));
        assertEquals("xssFilter", registration.getFilterName());
        assertEquals(Integer.MAX_VALUE, registration.getOrder());
        assertEquals(Arrays.asList("/*", "/book/*"), new ArrayList<>(registration.getUrlPatterns()));
        assertEquals("/api/health,/actuator", registration.getInitParameters().get("excludes"));
        assertEquals("true", registration.getInitParameters().get("enabled"));
    }

    @Test
    void JWT校验器应按当前环境JWT_SECRET给出对应结果() {
        JwtSecretValidator validator = new JwtSecretValidator();
        String secret = System.getenv("JWT_SECRET");
        if (secret == null || secret.isBlank()) {
            IllegalStateException ex = assertThrows(IllegalStateException.class, () -> validator.run(null));
            assertTrue(ex.getMessage().contains("JWT_SECRET"));
        } else {
            assertDoesNotThrow(() -> validator.run(null));
        }
    }

    @Test
    void JWT校验器应仅在prod环境生效() {
        Profile profile = JwtSecretValidator.class.getAnnotation(Profile.class);
        assertNotNull(profile);
        assertArrayEquals(new String[]{"prod"}, profile.value());
        assertTrue(ApplicationRunner.class.isAssignableFrom(JwtSecretValidator.class));
    }

    private void setField(Object target, String name, Object value) throws Exception {
        Field field = target.getClass().getDeclaredField(name);
        field.setAccessible(true);
        field.set(target, value);
    }
}
