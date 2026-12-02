package com.java2nb.novel.core.utils;

import com.java2nb.novel.core.enums.ResponseStatus;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import io.github.xxyopen.web.exception.BusinessException;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.mock.web.MockMultipartFile;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.IOException;
import java.lang.reflect.Field;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;

import static org.junit.jupiter.api.Assertions.*;

/**
 * FileUtil 单元测试：图片校验、文件写入、上传与网络图片本地化。
 * 使用本地 HttpServer 与临时目录，不依赖外部网络。
 */
class FileUtilTest {

    @TempDir
    Path tempDir;

    private static HttpServer server;
    private static String baseUrl;
    private static byte[] pngBytes;

    @BeforeAll
    static void prepare() throws Exception {
        BufferedImage image = new BufferedImage(2, 2, BufferedImage.TYPE_INT_RGB);
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        ImageIO.write(image, "png", out);
        pngBytes = out.toByteArray();

        server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        server.createContext("/valid/pic.png", exchange -> respond(exchange, pngBytes));
        server.createContext("/invalid/pic.png", exchange ->
            respond(exchange, "not an image".getBytes(StandardCharsets.UTF_8)));
        server.start();
        baseUrl = "http://127.0.0.1:" + server.getAddress().getPort();
    }

    @AfterAll
    static void stopServer() {
        server.stop(0);
    }

    @BeforeEach
    void resetProxy() throws Exception {
        // 避免其他测试设置的静态代理影响本地 HTTP 请求
        Field field = RestTemplates.class.getDeclaredField("httpProxyProperties");
        field.setAccessible(true);
        field.set(null, null);
    }

    private static void respond(HttpExchange exchange, byte[] bytes) throws IOException {
        exchange.sendResponseHeaders(200, bytes.length);
        try (var out = exchange.getResponseBody()) {
            out.write(bytes);
        }
    }

    @Test
    @DisplayName("isImage_图片返回true普通文本返回false")
    void isImage_shouldDetectImageByContent() throws Exception {
        Path image = tempDir.resolve("real.png");
        Files.write(image, pngBytes);
        Path text = tempDir.resolve("note.txt");
        Files.writeString(text, "hello");

        assertTrue(FileUtil.isImage(image.toFile()));
        assertFalse(FileUtil.isImage(text.toFile()));
    }

    @Test
    @DisplayName("writeContentToFile_自动创建父目录并写入内容")
    void writeContentToFile_shouldCreateParentsAndWriteContent() throws Exception {
        FileUtil.writeContentToFile(tempDir.toString() + "/", "/sub/dir/file.txt", "abc123");

        assertEquals("abc123", Files.readString(tempDir.resolve("sub/dir/file.txt")));
    }

    @Test
    @DisplayName("writeContentToFile_父路径为文件时抛出运行时异常")
    void writeContentToFile_shouldThrowWhenParentIsFile() throws Exception {
        Path blocker = tempDir.resolve("blocker");
        Files.writeString(blocker, "x");

        RuntimeException ex = assertThrows(RuntimeException.class,
            () -> FileUtil.writeContentToFile(tempDir.toString() + "/", "/blocker/child.txt", "abc"));
        assertEquals("文件写入失败", ex.getMessage());
    }

    @Test
    @DisplayName("multipart2Local_保存图片并返回相对访问路径")
    void multipart2Local_shouldSaveImageAndReturnRelativePath() throws Exception {
        MockMultipartFile file = new MockMultipartFile("file", "photo.png", "image/png", pngBytes);

        String path = FileUtil.multipart2Local(file, tempDir.toString(), "/localPic/");

        assertTrue(path.startsWith("/localPic/"), path);
        assertTrue(path.endsWith(".png"), path);
        File saved = Paths.get(tempDir.toString() + path).toFile();
        assertTrue(saved.exists(), path);
        assertTrue(FileUtil.isImage(saved));
    }

    @Test
    @DisplayName("multipart2Local_保存路径末尾斜杠被规范化")
    void multipart2Local_shouldNormalizeTrailingSlashes() {
        MockMultipartFile file = new MockMultipartFile("file", "photo.png", "image/png", pngBytes);

        String path = FileUtil.multipart2Local(file, tempDir.toString() + "///", "/localPic/");

        assertFalse(path.startsWith("//"), path);
        assertTrue(path.startsWith("/localPic/"), path);
    }

    @Test
    @DisplayName("multipart2Local_非图片文件抛出FILE_NOT_IMAGE业务异常")
    void multipart2Local_shouldRejectNonImage() {
        MockMultipartFile file = new MockMultipartFile("file", "note.txt", "text/plain",
            "not an image".getBytes(StandardCharsets.UTF_8));

        BusinessException ex = assertThrows(BusinessException.class,
            () -> FileUtil.multipart2Local(file, tempDir.toString(), "/localPic/"));
        assertSame(ResponseStatus.FILE_NOT_IMAGE, ex.getResultCode());
    }

    @Test
    @DisplayName("network2Local_下载合法图片返回相对路径")
    void network2Local_shouldSaveValidImage() {
        String path = FileUtil.network2Local(baseUrl + "/valid/pic.png", tempDir.toString(), "/netPic/");

        assertTrue(path.startsWith("/netPic/"), path);
        assertTrue(Paths.get(tempDir.toString() + path).toFile().exists(), path);
    }

    @Test
    @DisplayName("network2Local_非图片内容返回默认图片路径")
    void network2Local_shouldReturnDefaultForInvalidImage() {
        assertEquals("/images/default.gif",
            FileUtil.network2Local(baseUrl + "/invalid/pic.png", tempDir.toString(), "/netPic/"));
    }

    @Test
    @DisplayName("network2Local_下载失败返回默认图片路径")
    void network2Local_shouldReturnDefaultOnFailure() {
        assertEquals("/images/default.gif",
            FileUtil.network2Local("http://127.0.0.1:1/pic.png", tempDir.toString(), "/netPic/"));
    }
}
