package com.java2nb.novel.core.bean;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * DiskInfo 容量换算测试
 */
class DiskInfoTest {

    @Test
    void 字节应按1024进制换算为GB() {
        long oneGB = 1024L * 1024 * 1024;
        DiskInfo info = new DiskInfo("/data", oneGB, oneGB / 2, 0.5);

        assertEquals("/data", info.getPath());
        assertEquals(1.0, info.getTotalGB(), 0.0001);
        assertEquals(0.5, info.getFreeGB(), 0.0001);
        assertEquals(0.5, info.getUsage(), 0.0001);
    }

    @Test
    void 不足1GB的字节应换算为小数() {
        DiskInfo info = new DiskInfo("/tmp", 512L * 1024 * 1024, 0, 1.0);
        assertEquals(0.5, info.getTotalGB(), 0.0001);
        assertEquals(0.0, info.getFreeGB(), 0.0001);
        assertEquals(1.0, info.getUsage(), 0.0001);
    }

    @Test
    void 字段应可通过setter覆盖() {
        DiskInfo info = new DiskInfo("/data", 0, 0, 0);
        info.setPath("/new");
        info.setTotalGB(100.5);
        info.setFreeGB(20.25);
        info.setUsage(0.8);

        assertEquals("/new", info.getPath());
        assertEquals(100.5, info.getTotalGB());
        assertEquals(20.25, info.getFreeGB());
        assertEquals(0.8, info.getUsage());
    }
}
