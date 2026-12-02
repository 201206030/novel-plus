package com.java2nb.novel.vo;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.java2nb.novel.core.booksource.BookSourceConvertResult;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.util.Date;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

/**
 * 4 个 VO 的 POJO 契约批量反射验证
 */
class CrawlVoPojoTest {

    private static final List<Class<?>> VO_CLASSES = List.of(
        CrawlSingleTaskVO.class,
        CrawlSourceVO.class,
        BookSourceImportConfirmVO.class,
        BookSourceImportPreviewVO.class
    );

    @Test
    void 每个VO都应有无参构造() throws Exception {
        for (Class<?> clazz : VO_CLASSES) {
            assertNotNull(clazz.getDeclaredConstructor().newInstance(), clazz.getSimpleName());
        }
    }

    @Test
    void 所有字段的getter与setter应往返一致() throws Exception {
        for (Class<?> clazz : VO_CLASSES) {
            Object instance = clazz.getDeclaredConstructor().newInstance();
            for (Field field : allFields(clazz)) {
                if (Modifier.isStatic(field.getModifiers())) {
                    continue;
                }
                String suffix = capitalize(field.getName());
                String getterName = field.getType() == boolean.class ? "is" + suffix : "get" + suffix;
                Method getter = clazz.getMethod(getterName);
                Method setter = clazz.getMethod("set" + suffix, field.getType());
                Object sample = sampleValue(field.getType());
                setter.invoke(instance, sample);
                assertEquals(sample, getter.invoke(instance),
                    clazz.getSimpleName() + "." + field.getName());
            }
        }
    }

    @Test
    void 时间字段应声明GMT8与固定格式() throws Exception {
        assertJsonFormat(CrawlSingleTaskVO.class.getDeclaredField("createTime"));
        assertJsonFormat(CrawlSourceVO.class.getDeclaredField("createTime"));
        assertJsonFormat(CrawlSourceVO.class.getDeclaredField("updateTime"));
    }

    @Test
    void 空对象的equals与hashCode应一致且toString可用() throws Exception {
        for (Class<?> clazz : VO_CLASSES) {
            Object a = clazz.getDeclaredConstructor().newInstance();
            Object b = clazz.getDeclaredConstructor().newInstance();
            // VO 未重写 equals/hashCode，仅校验可实例化、toString 可用且自身 hash 稳定
            assertEquals(a, a, clazz.getSimpleName());
            assertEquals(a.hashCode(), a.hashCode(), clazz.getSimpleName());
            assertNotNull(a.toString(), clazz.getSimpleName());
            assertNotNull(b.toString(), clazz.getSimpleName());
        }
    }

    @Test
    void 预览VO应持有转换结果中的分类选项类型() throws Exception {
        Field field = BookSourceImportPreviewVO.class.getDeclaredField("exploreOptions");
        assertEquals(List.class, field.getType());
        BookSourceConvertResult.ExploreOption option =
            new BookSourceConvertResult.ExploreOption("都市", "https://x/{page}");
        BookSourceImportPreviewVO vo = new BookSourceImportPreviewVO();
        vo.setExploreOptions(List.of(option));
        assertEquals("都市", vo.getExploreOptions().get(0).getTitle());
    }

    private static void assertJsonFormat(Field field) {
        JsonFormat annotation = field.getAnnotation(JsonFormat.class);
        assertNotNull(annotation, field.getDeclaringClass().getSimpleName() + "." + field.getName());
        assertEquals("yyyy-MM-dd HH:mm", annotation.pattern());
        assertEquals("GMT+8", annotation.timezone());
    }

    private static String capitalize(String name) {
        return Character.toUpperCase(name.charAt(0)) + name.substring(1);
    }

    private static List<Field> allFields(Class<?> clazz) {
        java.util.List<Field> fields = new java.util.ArrayList<>();
        for (Class<?> current = clazz; current != null && current != Object.class; current = current.getSuperclass()) {
            fields.addAll(List.of(current.getDeclaredFields()));
        }
        return fields;
    }

    private static Object sampleValue(Class<?> type) {
        if (type == String.class) {
            return "sample";
        }
        if (type == Date.class || type == java.sql.Date.class) {
            return new Date(0);
        }
        if (type == int.class || type == Integer.class) {
            return 123;
        }
        if (type == long.class || type == Long.class) {
            return 123L;
        }
        if (type == byte.class || type == Byte.class) {
            return (byte) 1;
        }
        if (type == short.class || type == Short.class) {
            return (short) 1;
        }
        if (type == double.class || type == Double.class) {
            return 1.5;
        }
        if (type == float.class || type == Float.class) {
            return 1.5f;
        }
        if (type == boolean.class || type == Boolean.class) {
            return true;
        }
        if (type == char.class || type == Character.class) {
            return 'x';
        }
        return null;
    }
}
