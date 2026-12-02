package com.java2nb.novel.core.serialize;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.annotation.JsonSerialize;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/**
 * CommentUserNameSerialize 单元测试：评论用户名按脱敏规则输出。
 */
class CommentUserNameSerializeTest {

    private final ObjectMapper objectMapper = new ObjectMapper();

    static class Sample {
        @JsonSerialize(using = CommentUserNameSerialize.class)
        public String userName;

        Sample(String userName) {
            this.userName = userName;
        }
    }

    private String serialize(String name) throws Exception {
        return objectMapper.writeValueAsString(new Sample(name));
    }

    @Test
    void 手机号被中间四位脱敏() throws Exception {
        assertEquals("{\"userName\":\"138****5678\"}", serialize("13812345678"));
    }

    @Test
    void 普通昵称保持原样() throws Exception {
        assertEquals("{\"userName\":\"书虫\"}", serialize("书虫"));
    }

    @Test
    void 空值与空串按匿名用户输出() throws Exception {
        assertDoesNotThrow(() -> serialize(null));
        assertEquals("{\"userName\":\"匿名用户\"}", serialize(""));
    }

    @Test
    void 与NameMaskUtil脱敏结果一致() throws Exception {
        String name = "13900001111";
        assertTrue(serialize(name).contains(com.java2nb.novel.core.utils.NameMaskUtil.maskIfNeeded(name)));
    }
}
