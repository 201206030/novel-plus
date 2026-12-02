package com.java2nb.novel.core.utils;

import org.junit.jupiter.api.Test;

import java.lang.reflect.Field;
import java.lang.reflect.Modifier;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Constants 单元测试：验证常量取值与"无状态常量类"的语义。
 */
class ConstantsTest {

    @Test
    void 缓存与模板相关常量应保持固定取值() {
        assertEquals("templatePathPrefixKey", Constants.TEMPLATE_PATH_PREFIX_KEY);
        assertEquals("userClientMarkKey", Constants.USER_CLIENT_MARK_KEY);
        assertEquals(5, Constants.OBJECT_JSON_CACHE_EXIST_LENGTH);
        assertEquals(31, Constants.INDEX_BOOK_SETTING_NUM);
        assertEquals(Integer.valueOf(10), Constants.ADD_MAX_VISIT_COUNT);
    }

    @Test
    void 本地图片前缀应带首尾斜杠() {
        assertEquals("/localPic/", Constants.LOCAL_PIC_PREFIX);
        assertTrue(Constants.LOCAL_PIC_PREFIX.startsWith("/"));
        assertTrue(Constants.LOCAL_PIC_PREFIX.endsWith("/"));
    }

    @Test
    void 常量字段应全部是公开的静态不可变字段() {
        Field[] fields = Constants.class.getDeclaredFields();
        assertTrue(fields.length > 0);
        for (Field field : fields) {
            assertTrue(Modifier.isPublic(field.getModifiers()), field.getName());
            assertTrue(Modifier.isStatic(field.getModifiers()), field.getName());
            assertTrue(Modifier.isFinal(field.getModifiers()), field.getName());
        }
    }
}
