package com.java2nb.novel.core.advice;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.converter.json.Jackson2ObjectMapperBuilder;

import java.util.LinkedHashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

/**
 * CustomResponseBodyAdvice 单元测试：Long 字段序列化为字符串以避免前端精度丢失。
 */
class CustomResponseBodyAdviceTest {

    private CustomResponseBodyAdvice advice;
    private ObjectMapper objectMapper;

    @BeforeEach
    void setUp() {
        advice = new CustomResponseBodyAdvice(Jackson2ObjectMapperBuilder.json());
        objectMapper = new ObjectMapper();
    }

    @Test
    void 支持所有Controller返回值() {
        assertTrue(advice.supports(null, null));
    }

    @Test
    void 空响应体保持为空() {
        assertNull(advice.beforeBodyWrite(null, null, null, null, null, null));
    }

    @Test
    void Long字段被序列化为字符串() throws Exception {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("id", 1234567890123456789L);
        body.put("count", 5);

        Object converted = advice.beforeBodyWrite(body, null, null, null, null, null);
        JsonNode node = objectMapper.readTree(objectMapper.writeValueAsString(converted));

        assertTrue(node.get("id").isTextual());
        assertEquals("1234567890123456789", node.get("id").asText());
        assertTrue(node.get("count").isNumber());
    }

    @Test
    void 嵌套对象中的Long同样转字符串() throws Exception {
        Map<String, Object> inner = new LinkedHashMap<>();
        inner.put("bookId", 9999999999999999L);
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("data", inner);

        Object converted = advice.beforeBodyWrite(body, null, null, null, null, null);
        JsonNode node = objectMapper.readTree(objectMapper.writeValueAsString(converted));

        assertTrue(node.get("data").get("bookId").isTextual());
    }
}
