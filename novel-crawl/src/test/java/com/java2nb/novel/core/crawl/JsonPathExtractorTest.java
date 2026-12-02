package com.java2nb.novel.core.crawl;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * JsonPathExtractor 提取测试
 */
class JsonPathExtractorTest {

    private static final String JSON = "{\"name\":\" 书名 \",\"count\":12,\"flag\":true,"
        + "\"chapters\":[{\"name\":\"第一章\",\"url\":\"/c/1.html\"},{\"name\":\"第二章\",\"url\":\"/c/2.html\"}],"
        + "\"meta\":{\"k\":\"v\"}}";

    @Test
    void 应提取单字段并去空白() {
        assertEquals("书名", new JsonPathExtractor(JSON).extractFirst("$.name"));
    }

    @Test
    void 数字与布尔应转为字符串() {
        JsonPathExtractor extractor = new JsonPathExtractor(JSON);
        assertEquals("12", extractor.extractFirst("$.count"));
        assertEquals("true", extractor.extractFirst("$.flag"));
    }

    @Test
    void 通配符应提取数组全部字段() {
        List<String> names = new JsonPathExtractor(JSON).extractAll("$.chapters[*].name");
        assertEquals(2, names.size());
        assertEquals("第一章", names.get(0));
        assertEquals("第二章", names.get(1));
    }

    @Test
    void 对象结果应返回JSON字符串() {
        String value = new JsonPathExtractor(JSON).extractFirst("$.chapters[0]");
        assertTrue(value.contains("第一章"));
        assertTrue(value.contains("/c/1.html"));
    }

    @Test
    void 路径不存在应返回空列表() {
        assertTrue(new JsonPathExtractor(JSON).extractAll("$.not.exist").isEmpty());
    }

    @Test
    void 应支持二次正则截取() {
        List<String> ids = new JsonPathExtractor(JSON).extractAll("$.chapters[*].url|/(\\d+)\\.html");
        assertEquals(2, ids.size());
        assertEquals("1", ids.get(0));
        assertEquals("2", ids.get(1));
    }

    @Test
    void 非法JSON内容当前返回空列表() {
        // 当前行为：CONF 开启 SUPPRESS_EXCEPTIONS，非法 JSON 不抛异常而是返回空列表
        assertTrue(new JsonPathExtractor("not json").extractAll("$.name").isEmpty());
    }
}
