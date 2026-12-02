package com.java2nb.novel.core.config;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/**
 * HttpProxyProperties 单元测试：配置项默认值与 getter/setter 往返。
 */
class HttpProxyPropertiesTest {

    @Test
    void 默认配置全为空() {
        HttpProxyProperties properties = new HttpProxyProperties();

        assertNull(properties.getEnabled());
        assertNull(properties.getIp());
        assertNull(properties.getPort());
        assertNull(properties.getUsername());
        assertNull(properties.getPassword());
    }

    @Test
    void 配置项可完整赋值并读回() {
        HttpProxyProperties properties = new HttpProxyProperties();
        properties.setEnabled(true);
        properties.setIp("127.0.0.1");
        properties.setPort(7890);
        properties.setUsername("user");
        properties.setPassword("pwd");

        assertEquals(Boolean.TRUE, properties.getEnabled());
        assertEquals("127.0.0.1", properties.getIp());
        assertEquals(7890, properties.getPort());
        assertEquals("user", properties.getUsername());
        assertEquals("pwd", properties.getPassword());
    }

    @Test
    void 相同配置内容视为相等() {
        HttpProxyProperties a = new HttpProxyProperties();
        a.setEnabled(false);
        a.setIp("10.0.0.1");
        HttpProxyProperties b = new HttpProxyProperties();
        b.setEnabled(false);
        b.setIp("10.0.0.1");

        assertEquals(a, b);
        assertEquals(a.hashCode(), b.hashCode());
    }
}
