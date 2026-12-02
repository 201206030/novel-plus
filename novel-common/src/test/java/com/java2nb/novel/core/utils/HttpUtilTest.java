package com.java2nb.novel.core.utils;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;

import static org.junit.jupiter.api.Assertions.*;

/**
 * HttpUtil 单元测试：使用本地 HttpServer 验证 GET 请求、字符集校验与异常处理。
 */
class HttpUtilTest {

    private static HttpServer server;
    private static String baseUrl;
    private static volatile int responseStatus;
    private static volatile String responseBody;
    private static volatile String lastUserAgent;

    @BeforeAll
    static void startServer() throws IOException {
        server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        server.createContext("/page", exchange -> respond(exchange));
        server.start();
        baseUrl = "http://127.0.0.1:" + server.getAddress().getPort() + "/page";
    }

    @AfterAll
    static void stopServer() {
        server.stop(0);
    }

    @BeforeEach
    void resetServerState() {
        responseStatus = 200;
        responseBody = "hello world";
        lastUserAgent = null;
    }

    private static void respond(HttpExchange exchange) throws IOException {
        lastUserAgent = exchange.getRequestHeaders().getFirst("user-agent");
        byte[] bytes = responseBody.getBytes(StandardCharsets.UTF_8);
        exchange.sendResponseHeaders(responseStatus, bytes.length);
        try (var out = exchange.getResponseBody()) {
            out.write(bytes);
        }
    }

    @Test
    @DisplayName("getByHttpClientWithChrome_非法字符集直接返回null")
    void getByHttpClientWithChrome_shouldRejectInvalidCharset() {
        assertNull(HttpUtil.getByHttpClientWithChrome(baseUrl, "NOT_A_CHARSET"));
        assertNull(lastUserAgent, "非法字符集时不应发起请求");
    }

    @Test
    @DisplayName("getByHttpClientWithChrome_成功请求返回响应体并设置浏览器UA")
    void getByHttpClientWithChrome_shouldReturnBodyAndBrowserUserAgent() {
        assertEquals("hello world", HttpUtil.getByHttpClientWithChrome(baseUrl));
        assertNotNull(lastUserAgent);
        assertTrue(lastUserAgent.contains("Chrome")
                || lastUserAgent.contains("Firefox")
                || lastUserAgent.contains("Safari"),
            "UA 应来自 USER_AGENTS 列表，实际为 " + lastUserAgent);
    }

    @Test
    @DisplayName("getByHttpClientWithChrome_指定字符集与无参重载行为一致")
    void getByHttpClientWithChrome_shouldSupportExplicitCharset() {
        assertEquals("hello world", HttpUtil.getByHttpClientWithChrome(baseUrl, "UTF-8"));
        assertEquals(HttpUtil.getByHttpClientWithChrome(baseUrl),
            HttpUtil.getByHttpClientWithChrome(baseUrl, "utf-8"));
    }

    @Test
    @DisplayName("getByHttpClientWithChrome_非200响应返回null")
    void getByHttpClientWithChrome_shouldReturnNullForNonOkStatus() {
        responseStatus = 404;
        assertNull(HttpUtil.getByHttpClientWithChrome(baseUrl));
    }

    @Test
    @DisplayName("getByHttpClientWithChrome_连接失败返回null")
    void getByHttpClientWithChrome_shouldReturnNullOnConnectionFailure() {
        assertNull(HttpUtil.getByHttpClientWithChrome("http://127.0.0.1:1/page"));
    }
}
