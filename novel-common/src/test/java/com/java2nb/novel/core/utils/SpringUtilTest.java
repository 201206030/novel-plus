package com.java2nb.novel.core.utils;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.context.ApplicationContext;

import java.lang.reflect.Field;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

/**
 * SpringUtil 单元测试：使用 mock ApplicationContext 验证静态上下文与 getBean 委托逻辑。
 */
class SpringUtilTest {

    private static class SampleBean {
    }

    @BeforeEach
    @AfterEach
    void resetContext() throws Exception {
        Field field = SpringUtil.class.getDeclaredField("applicationContext");
        field.setAccessible(true);
        field.set(null, null);
    }

    @Test
    @DisplayName("setApplicationContext_首次注入后可通过静态方法获取")
    void setApplicationContext_shouldStoreContext() {
        ApplicationContext context = mock(ApplicationContext.class);
        new SpringUtil().setApplicationContext(context);

        assertSame(context, SpringUtil.getApplicationContext());
    }

    @Test
    @DisplayName("setApplicationContext_已注入时不覆盖原有上下文")
    void setApplicationContext_shouldNotOverrideExistingContext() {
        ApplicationContext first = mock(ApplicationContext.class);
        ApplicationContext second = mock(ApplicationContext.class);
        SpringUtil util = new SpringUtil();
        util.setApplicationContext(first);
        util.setApplicationContext(second);

        assertSame(first, SpringUtil.getApplicationContext());
    }

    @Test
    @DisplayName("getBean_按名称委托给ApplicationContext")
    void getBeanByName_shouldDelegate() {
        ApplicationContext context = mock(ApplicationContext.class);
        new SpringUtil().setApplicationContext(context);
        SampleBean bean = new SampleBean();
        when(context.getBean("sampleBean")).thenReturn(bean);

        assertSame(bean, SpringUtil.getBean("sampleBean"));
        verify(context).getBean("sampleBean");
    }

    @Test
    @DisplayName("getBean_按类型委托给ApplicationContext")
    void getBeanByType_shouldDelegate() {
        ApplicationContext context = mock(ApplicationContext.class);
        new SpringUtil().setApplicationContext(context);
        SampleBean bean = new SampleBean();
        when(context.getBean(SampleBean.class)).thenReturn(bean);

        assertSame(bean, SpringUtil.getBean(SampleBean.class));
        verify(context).getBean(SampleBean.class);
    }

    @Test
    @DisplayName("getBean_按名称与类型委托给ApplicationContext")
    void getBeanByNameAndType_shouldDelegate() {
        ApplicationContext context = mock(ApplicationContext.class);
        new SpringUtil().setApplicationContext(context);
        SampleBean bean = new SampleBean();
        when(context.getBean("sampleBean", SampleBean.class)).thenReturn(bean);

        assertSame(bean, SpringUtil.getBean("sampleBean", SampleBean.class));
        verify(context).getBean("sampleBean", SampleBean.class);
    }

    @Test
    @DisplayName("getBean_未注入上下文时抛出空指针")
    void getBean_shouldFailWithoutContext() {
        assertNull(SpringUtil.getApplicationContext());
        assertThrows(NullPointerException.class, () -> SpringUtil.getBean("any"));
    }
}
