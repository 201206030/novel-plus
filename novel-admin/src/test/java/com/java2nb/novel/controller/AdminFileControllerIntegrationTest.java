package com.java2nb.novel.controller;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.mock.web.MockMultipartFile;

import java.lang.reflect.Field;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

/**
 * FileController（后台）集成测试：图片上传的扩展名白名单校验与落盘路径生成。
 */
class AdminFileControllerIntegrationTest {

    private FileController controller;

    @TempDir
    Path tempDir;

    @BeforeEach
    void setUp() throws Exception {
        controller = new FileController();
        Field field = FileController.class.getDeclaredField("picSavePath");
        field.setAccessible(true);
        field.set(controller, tempDir.toString());
    }

    private MockMultipartFile file(String name, byte[] content) {
        return new MockMultipartFile("wangeditor-file", name, "image/jpeg", content);
    }

    @Test
    @SuppressWarnings("unchecked")
    void 上传允许的图片格式返回可访问地址() {
        Map<String, Object> resp = controller.upload(new MockMultipartFile[] {file("cover.JPG", "img".getBytes())});

        assertEquals(0, resp.get("errno"));
        List<Map<String, Object>> data = (List<Map<String, Object>>) resp.get("data");
        assertEquals(1, data.size());
        String url = (String) data.get(0).get("url");
        assertTrue(url.startsWith("/localPic/"), url);
        assertTrue(url.endsWith(".jpg"), url);
        assertEquals("cover.JPG", data.get(0).get("alt"));
        assertEquals(url, data.get(0).get("href"));
        assertTrue(Files.exists(tempDir.resolve("localPic").resolve(url.substring("/localPic/".length()))));
    }

    @Test
    void 上传不支持的格式返回错误提示() {
        Map<String, Object> resp = controller.upload(new MockMultipartFile[] {file("evil.exe", "x".getBytes())});

        assertEquals(1, resp.get("errno"));
        assertTrue(String.valueOf(resp.get("message")).contains("不支持的图片格式"));
    }

    @Test
    void 文件名无扩展名时按不支持处理() {
        Map<String, Object> resp = controller.upload(new MockMultipartFile[] {file("noext", "x".getBytes())});

        assertEquals(1, resp.get("errno"));
    }

    @Test
    void 多个文件全部通过时逐个返回地址() {
        Map<String, Object> resp = controller.upload(new MockMultipartFile[] {
            file("a.png", "1".getBytes()), file("b.webp", "2".getBytes())});

        assertEquals(0, resp.get("errno"));
        assertEquals(2, ((List<?>) resp.get("data")).size());
    }

    @Test
    void 任一文件格式非法时整体返回错误() {
        Map<String, Object> resp = controller.upload(new MockMultipartFile[] {
            file("a.png", "1".getBytes()), file("b.txt", "2".getBytes())});

        assertEquals(1, resp.get("errno"));
        assertNull(resp.get("data"));
    }
}
