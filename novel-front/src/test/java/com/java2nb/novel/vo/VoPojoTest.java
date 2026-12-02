package com.java2nb.novel.vo;

import org.junit.jupiter.api.Test;

import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/**
 * 前台 VO 批量测试：全部视图对象可无参实例化，字段 getter/setter 往返一致。
 */
class VoPojoTest {

    private static final List<Class<?>> VOS = List.of(
        AiPlanProgressVO.class, SubscribeDetailVO.class, RechargeRecordVO.class, UserMessageVO.class,
        BookSpVO.class, BookListVO.class, BookListItemVO.class, UserFeedbackVO.class,
        BookCommentReplyVO.class, BookReadHistoryVO.class, BookParagraphCommentVO.class, NewsVO.class,
        BookCommentVO.class, IncomeRuleVO.class, BookShelfVO.class, BookSettingVO.class,
        BookVO.class, BookIncomeSummaryVO.class, EsBookVO.class
    );

    private static Object sampleValue(Class<?> type) {
        if (type == String.class) {
            return "测试";
        }
        if (type == Long.class) {
            return 123L;
        }
        if (type == Integer.class) {
            return 7;
        }
        if (type == Byte.class) {
            return (byte) 1;
        }
        if (type == Boolean.class) {
            return true;
        }
        if (type == java.util.Date.class) {
            return new java.util.Date();
        }
        if (type == java.math.BigDecimal.class) {
            return new java.math.BigDecimal("9.90");
        }
        return null;
    }

    @Test
    void 所有VO都能无参实例化() {
        for (Class<?> clazz : VOS) {
            assertDoesNotThrow(() -> {
                Constructor<?> constructor = clazz.getDeclaredConstructor();
                constructor.setAccessible(true);
                assertNotNull(constructor.newInstance());
            }, clazz.getSimpleName() + " 缺少可用的无参构造");
        }
    }

    @Test
    void 所有VO字段getter与setter往返一致() throws Exception {
        List<String> problems = new ArrayList<>();
        for (Class<?> clazz : VOS) {
            Constructor<?> constructor = clazz.getDeclaredConstructor();
            constructor.setAccessible(true);
            Object instance = constructor.newInstance();

            for (Field field : clazz.getDeclaredFields()) {
                if (Modifier.isStatic(field.getModifiers()) || Modifier.isFinal(field.getModifiers())) {
                    continue;
                }
                Object value = sampleValue(field.getType());
                if (value == null) {
                    continue;
                }
                String suffix = Character.toUpperCase(field.getName().charAt(0)) + field.getName().substring(1);
                try {
                    clazz.getMethod("set" + suffix, field.getType()).invoke(instance, value);
                    Object read = clazz.getMethod("get" + suffix).invoke(instance);
                    if (!value.equals(read)) {
                        problems.add(clazz.getSimpleName() + "." + field.getName() + " 往返不一致");
                    }
                } catch (NoSuchMethodException ignored) {
                    // 非标准 JavaBean 命名的字段跳过
                }
            }
        }
        assertTrue(problems.isEmpty(), String.join(", ", problems));
    }

    @Test
    void 视图对象字段互不影响() {
        BookVO a = new BookVO();
        BookVO b = new BookVO();
        a.setBookName("长夜行");

        assertEquals("长夜行", a.getBookName());
        assertNull(b.getBookName());
    }
}
