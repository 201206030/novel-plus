package com.java2nb.novel.service.impl;

import com.java2nb.novel.core.utils.FileUtil;
import com.java2nb.novel.entity.BookContent;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.MockedStatic;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.List;

import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;

/**
 * FileBookContentServiceImpl 文件存储实现测试
 */
class FileBookContentServiceImplTest {

    private FileBookContentServiceImpl service;

    @BeforeEach
    void setUp() {
        service = new FileBookContentServiceImpl();
        ReflectionTestUtils.setField(service, "fileSavePath", "/data/novel");
    }

    private static BookContent content(long indexId, String text) {
        BookContent content = new BookContent();
        content.setIndexId(indexId);
        content.setContent(text);
        return content;
    }

    @Test
    void 单章保存应写入对应书籍章节文件() {
        try (MockedStatic<FileUtil> mocked = mockStatic(FileUtil.class)) {
            service.saveBookContent(content(2L, "正文"), 1L);
            mocked.verify(() -> FileUtil.writeContentToFile("/data/novel", "/1/2.txt", "正文"), times(1));
        }
    }

    @Test
    void 批量保存应对每章各写一次文件() {
        try (MockedStatic<FileUtil> mocked = mockStatic(FileUtil.class)) {
            service.saveBookContent(List.of(content(2L, "A"), content(3L, "B")), 1L);
            mocked.verify(() -> FileUtil.writeContentToFile("/data/novel", "/1/2.txt", "A"), times(1));
            mocked.verify(() -> FileUtil.writeContentToFile("/data/novel", "/1/3.txt", "B"), times(1));
        }
    }

    @Test
    void 更新正文应覆盖同一文件() {
        try (MockedStatic<FileUtil> mocked = mockStatic(FileUtil.class)) {
            service.updateBookContent(content(4L, "新正文"), 7L);
            mocked.verify(() -> FileUtil.writeContentToFile("/data/novel", "/7/4.txt", "新正文"), times(1));
        }
    }
}
