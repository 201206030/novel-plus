package com.java2nb.novel.core.config;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.format.support.DefaultFormattingConversionService;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistration;
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistry;

import java.util.Date;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * 后台 MVC 配置单元测试。
 *
 * <p>覆盖：日期转换器注册、上传图片静态资源映射路径拼接（含结尾斜杠补齐）。</p>
 */
class WebMvcConfigTest {

    private WebMvcConfig config;

    @BeforeEach
    void setUp() {
        config = new WebMvcConfig();
    }

    @Test
    @DisplayName("注册表单日期转换器，支持 yyyy-MM-dd 等格式")
    void addFormattersRegistersDateConverter() {
        DefaultFormattingConversionService service = new DefaultFormattingConversionService();

        config.addFormatters(service);

        assertThat(service.canConvert(String.class, Date.class)).isTrue();
        assertThat(service.convert("2021-05-06", Date.class)).isNotNull();
        assertThat(service.convert("", Date.class)).isNull();
        assertThatThrownBy(() -> service.convert("2021/05/06", Date.class)).isNotNull();
    }

    @Test
    @DisplayName("上传目录无结尾斜杠时自动补齐，映射到 /localPic/**")
    void addResourceHandlersAppendSlash() {
        ReflectionTestUtils.setField(config, "picSavePath", "/data/pic");
        ResourceHandlerRegistry registry = mock(ResourceHandlerRegistry.class);
        ResourceHandlerRegistration registration = mock(ResourceHandlerRegistration.class);
        when(registry.addResourceHandler(any(String[].class))).thenReturn(registration);
        when(registration.addResourceLocations(any(String[].class))).thenReturn(registration);

        config.addResourceHandlers(registry);

        verify(registry).addResourceHandler("/localPic/**");
        verify(registration).addResourceLocations("file:/data/pic/localPic/");
    }

    @Test
    @DisplayName("上传目录已带结尾斜杠时不重复拼接")
    void addResourceHandlersKeepExistingSlash() {
        ReflectionTestUtils.setField(config, "picSavePath", "/data/pic/");
        ResourceHandlerRegistry registry = mock(ResourceHandlerRegistry.class);
        ResourceHandlerRegistration registration = mock(ResourceHandlerRegistration.class);
        when(registry.addResourceHandler(any(String[].class))).thenReturn(registration);
        when(registration.addResourceLocations(anyString())).thenReturn(registration);

        config.addResourceHandlers(registry);

        verify(registration).addResourceLocations("file:/data/pic/localPic/");
    }
}
