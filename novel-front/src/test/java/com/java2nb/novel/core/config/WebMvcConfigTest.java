package com.java2nb.novel.core.config;

import com.java2nb.novel.core.converter.DateConverter;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.format.support.DefaultFormattingConversionService;
import org.springframework.web.servlet.config.annotation.CorsRegistration;
import org.springframework.web.servlet.config.annotation.CorsRegistry;
import org.springframework.web.servlet.config.annotation.InterceptorRegistration;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;

import java.util.Calendar;
import java.util.Date;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyBoolean;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * 前台 MVC 配置单元测试。
 *
 * <p>覆盖：表单日期转换器注册、AI 接口拦截器路径、跨域规则。</p>
 */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class WebMvcConfigTest {

    @Mock
    private AiApiAuthInterceptor aiApiAuthInterceptor;

    private WebMvcConfig config;

    @BeforeEach
    void setUp() {
        config = new WebMvcConfig(aiApiAuthInterceptor);
    }

    @Test
    @DisplayName("注册表单日期转换器，支持 yyyy-MM-dd 等四种格式")
    void addFormattersRegistersDateConverter() {
        DefaultFormattingConversionService service = new DefaultFormattingConversionService();
        config.addFormatters(service);

        assertThat(service.canConvert(String.class, Date.class)).isTrue();
        Date date = service.convert("2020-01-02", Date.class);
        Calendar calendar = Calendar.getInstance();
        calendar.setTime(date);
        assertThat(calendar.get(Calendar.YEAR)).isEqualTo(2020);
        assertThat(calendar.get(Calendar.MONTH)).isEqualTo(Calendar.JANUARY);
        assertThat(calendar.get(Calendar.DAY_OF_MONTH)).isEqualTo(2);

        assertThat(service.convert("2020-01", Date.class)).isNotNull();
        assertThat(service.convert("2020-01-02 03:04", Date.class)).isNotNull();
        assertThat(service.convert("2020-01-02 03:04:05", Date.class)).isNotNull();
        assertThat(service.convert("", Date.class)).isNull();
        assertThatThrownBy(() -> service.convert("abc", Date.class)).isNotNull();
    }

    @Test
    @DisplayName("DateConverter 自身对非法格式抛出 IllegalArgumentException")
    void dateConverterRejectIllegalValue() {
        DateConverter converter = new DateConverter();
        assertThatThrownBy(() -> converter.convert("2020/01/02"))
            .isInstanceOf(IllegalArgumentException.class)
            .hasMessageContaining("Invalid boolean value");
    }

    @Test
    @DisplayName("注册 AI 接口鉴权拦截器并覆盖三类路径")
    void addInterceptorsRegistersAiAuthInterceptor() {
        InterceptorRegistry registry = mock(InterceptorRegistry.class);
        InterceptorRegistration registration = mock(InterceptorRegistration.class);
        when(registry.addInterceptor(aiApiAuthInterceptor)).thenReturn(registration);
        when(registration.addPathPatterns(any(String[].class))).thenReturn(registration);

        config.addInterceptors(registry);

        verify(registry).addInterceptor(aiApiAuthInterceptor);
        verify(registration).addPathPatterns(
            "/author/ai/**", "/author/aiAssistant/**", "/author/queryAiGenPic");
    }

    @Test
    @DisplayName("跨域规则放开全部来源、常用方法与请求头，并允许携带凭证")
    void addCorsMappings() {
        CorsRegistry registry = mock(CorsRegistry.class);
        CorsRegistration registration = mock(CorsRegistration.class);
        when(registry.addMapping("/**")).thenReturn(registration);
        when(registration.allowedOriginPatterns(any(String[].class))).thenReturn(registration);
        when(registration.allowedMethods(any(String[].class))).thenReturn(registration);
        when(registration.allowedHeaders(any(String[].class))).thenReturn(registration);
        when(registration.allowCredentials(anyBoolean())).thenReturn(registration);
        when(registration.maxAge(anyLong())).thenReturn(registration);

        config.addCorsMappings(registry);

        verify(registry).addMapping("/**");
        verify(registration).allowedOriginPatterns("*");
        verify(registration).allowedMethods("GET", "POST", "PUT", "DELETE", "OPTIONS");
        verify(registration).allowedHeaders("*");
        verify(registration).allowCredentials(true);
        verify(registration).maxAge(3600L);
    }
}
