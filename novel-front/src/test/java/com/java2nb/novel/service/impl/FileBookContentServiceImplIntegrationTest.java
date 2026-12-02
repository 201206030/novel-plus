package com.java2nb.novel.service.impl;

import com.java2nb.novel.entity.BookContent;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.File;
import java.io.FileNotFoundException;
import java.lang.reflect.Field;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.*;

/**
 * FileBookContentServiceImpl 集成测试：以临时目录验证 TXT 正文读取与行拼接行为。
 */
class FileBookContentServiceImplIntegrationTest {

    @TempDir
    Path tempDir;

    private FileBookContentServiceImpl service;

    @BeforeEach
    void setUp() throws Exception {
        service = new FileBookContentServiceImpl();
        Field field = FileBookContentServiceImpl.class.getDeclaredField("fileSavePath");
        field.setAccessible(true);
        field.set(service, tempDir.toString());
    }

    private void writeContent(long bookId, long indexId, String... lines) throws Exception {
        Path dir = tempDir.resolve(String.valueOf(bookId));
        Files.createDirectories(dir);
        Files.write(dir.resolve(indexId + ".txt"), java.util.List.of(lines), StandardCharsets.UTF_8);
    }

    @Test
    void 按目录ID读取TXT并直接拼接各行() throws Exception {
        writeContent(100L, 200L, "第一段", "第二段", "第三段");

        BookContent result = service.queryBookContent(100L, 200L);

        assertNotNull(result);
        assertEquals(200L, result.getIndexId());
        assertEquals("第一段第二段第三段", result.getContent());
    }

    @Test
    void 空文件返回空正文() throws Exception {
        writeContent(101L, 201L);

        BookContent result = service.queryBookContent(101L, 201L);

        assertNotNull(result);
        assertEquals("", result.getContent());
    }

    @Test
    void 文件不存在时抛出文件未找到异常记录当前行为() {
        assertThrows(FileNotFoundException.class, () -> service.queryBookContent(999L, 999L));
    }

    @Test
    void 不同书籍同目录号读取各自文件() throws Exception {
        writeContent(1L, 5L, "书A");
        writeContent(2L, 5L, "书B");

        assertEquals("书A", service.queryBookContent(1L, 5L).getContent());
        assertEquals("书B", service.queryBookContent(2L, 5L).getContent());
    }
}
