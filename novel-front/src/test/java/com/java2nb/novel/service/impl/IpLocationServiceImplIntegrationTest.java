package com.java2nb.novel.service.impl;

import com.java2nb.novel.core.utils.IpUtil;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.lionsoul.ip2region.xdb.Searcher;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

/**
 * IpLocationServiceImpl 集成测试：验证国内省份解析、国外返回国家、内网IP转公网递归解析及异常兜底。
 */
class IpLocationServiceImplIntegrationTest {

    private Searcher searcher;
    private IpLocationServiceImpl service;

    @BeforeEach
    void setUp() throws Exception {
        searcher = mock(Searcher.class);
        service = new IpLocationServiceImpl(searcher);
    }

    @Test
    void 中国IP返回去除省后缀的省份() throws Exception {
        when(searcher.search("1.2.3.4")).thenReturn("中国|0|湖北省|武汉市|电信");

        assertEquals("湖北", service.getLocation("1.2.3.4"));
        verify(searcher).search("1.2.3.4");
    }

    @Test
    void 直辖市不带省后缀时原样返回() throws Exception {
        when(searcher.search("1.1.1.1")).thenReturn("中国|0|北京市|北京市|联通");

        assertEquals("北京市", service.getLocation("1.1.1.1"));
    }

    @Test
    void 省份字段为0时返回国家() throws Exception {
        when(searcher.search("2.2.2.2")).thenReturn("中国|0|0|0|电信");

        assertEquals("中国", service.getLocation("2.2.2.2"));
    }

    @Test
    void 数据不足两个字段时返回国家() throws Exception {
        when(searcher.search("3.3.3.3")).thenReturn("中国|0");

        assertEquals("中国", service.getLocation("3.3.3.3"));
    }

    @Test
    void 非中国IP返回国家名() throws Exception {
        when(searcher.search("8.8.8.8")).thenReturn("美国|0|加利福尼亚|圣克拉拉|电信");

        assertEquals("美国", service.getLocation("8.8.8.8"));
    }

    @Test
    void 内网IP使用公网IP递归解析() throws Exception {
        when(searcher.search("192.168.1.1")).thenReturn("0|0|0|0|内网");
        when(searcher.search("5.5.5.5")).thenReturn("中国|0|广东省|深圳市|电信");

        try (var mocked = mockStatic(IpUtil.class)) {
            mocked.when(IpUtil::getPublicIP).thenReturn("5.5.5.5");

            assertEquals("广东", service.getLocation("192.168.1.1"));
            mocked.verify(IpUtil::getPublicIP);
        }
    }

    @Test
    void 内网IP取不到公网IP时返回未知地区() throws Exception {
        when(searcher.search("10.0.0.1")).thenReturn("0|0|0|0|内网");

        try (var mocked = mockStatic(IpUtil.class)) {
            mocked.when(IpUtil::getPublicIP).thenReturn("");

            assertEquals("未知地区", service.getLocation("10.0.0.1"));
        }
    }

    @Test
    void Searcher抛异常时返回未知地区() throws Exception {
        when(searcher.search(anyString())).thenThrow(new RuntimeException("ip2region error"));

        assertEquals("未知地区", service.getLocation("bad-ip"));
    }
}
