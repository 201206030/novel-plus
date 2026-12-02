package com.java2nb.novel.service.impl;

import com.java2nb.novel.core.utils.Constants;
import com.java2nb.novel.core.utils.FileUtil;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.web.multipart.MultipartFile;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

/**
 * LocalFileServiceImpl 集成测试：验证网络图片转存与上传均委托 FileUtil 并携带本地图片前缀。
 */
class LocalFileServiceImplIntegrationTest {

    private LocalFileServiceImpl service;

    @BeforeEach
    void setUp() {
        service = new LocalFileServiceImpl();
    }

    @Test
    void 网络图片转存委托FileUtil并返回本地路径() {
        try (var mocked = mockStatic(FileUtil.class)) {
            mocked.when(() -> FileUtil.network2Local("https://x.com/a.png", "/data", Constants.LOCAL_PIC_PREFIX))
                .thenReturn(Constants.LOCAL_PIC_PREFIX + "a.png");

            String result = service.transFile("https://x.com/a.png", "/data");

            assertEquals(Constants.LOCAL_PIC_PREFIX + "a.png", result);
            mocked.verify(() -> FileUtil.network2Local("https://x.com/a.png", "/data", Constants.LOCAL_PIC_PREFIX));
        }
    }

    @Test
    void 网络图片转存失败返回默认图片仍由FileUtil决定() {
        try (var mocked = mockStatic(FileUtil.class)) {
            mocked.when(() -> FileUtil.network2Local(anyString(), anyString(), anyString()))
                .thenReturn("/images/default.gif");

            assertEquals("/images/default.gif", service.transFile("bad-url", "/data"));
        }
    }

    @Test
    void 上传文件委托FileUtil并返回本地路径() {
        MultipartFile file = new MockMultipartFile("file", "b.png", "image/png", new byte[]{1, 2, 3});
        try (var mocked = mockStatic(FileUtil.class)) {
            mocked.when(() -> FileUtil.multipart2Local(file, "/data", Constants.LOCAL_PIC_PREFIX))
                .thenReturn(Constants.LOCAL_PIC_PREFIX + "b.png");

            String result = service.uploadFile(file, "/data");

            assertEquals(Constants.LOCAL_PIC_PREFIX + "b.png", result);
            mocked.verify(() -> FileUtil.multipart2Local(file, "/data", Constants.LOCAL_PIC_PREFIX));
        }
    }
}
