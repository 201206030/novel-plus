package com.java2nb.novel.vo;

import org.junit.jupiter.api.Test;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.math.BigDecimal;
import java.math.BigInteger;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/**
 * 后台 VO POJO 测试：反射批量验证 17 个 VO（含继承自 entity 的字段）
 * 的 getter/setter 往返一致性，覆盖 Lombok @Data 生成的方法。
 */
class AdminVoPojoTest {

    private static List<Class<?>> voClasses() {
        return List.of(
                AdminAiPlanVO.class, AdminAiPrefVO.class, AdminAiTaskVO.class,
                AdminAuthorIncomeVO.class, AdminBookCommentReplyVO.class,
                AdminBookCommentVO.class, AdminBookParagraphCommentVO.class,
                AdminBookSettingVO.class, AdminOrderPayVO.class,
                AdminUserBookListItemVO.class, AdminUserBookListVO.class,
                AdminUserBuyRecordVO.class, AdminUserFeedbackVO.class,
                AdminUserMessageVO.class, SysMenuVO.class, SysRoleVO.class,
                SysUserVO.class);
    }

    private static String cap(String name) {
        return Character.toUpperCase(name.charAt(0)) + name.substring(1);
    }

    private static Object sample(Class<?> type) {
        if (type == String.class) return "往返测试";
        if (type == Long.class || type == long.class) return 123456L;
        if (type == Integer.class || type == int.class) return 42;
        if (type == Byte.class || type == byte.class) return (byte) 7;
        if (type == Short.class || type == short.class) return (short) 9;
        if (type == Double.class || type == double.class) return 3.25d;
        if (type == Float.class || type == float.class) return 4.5f;
        if (type == Boolean.class || type == boolean.class) return Boolean.TRUE;
        if (type == Character.class || type == char.class) return 'A';
        if (type == Date.class) return new Date(1700000000000L);
        if (type == BigDecimal.class) return new BigDecimal("123.45");
        if (type == BigInteger.class) return BigInteger.valueOf(987654321L);
        if (type.isEnum()) return type.getEnumConstants()[0];
        throw new IllegalArgumentException("未识别的字段类型：" + type.getName());
    }

    private static List<Field> allFields(Class<?> type) {
        List<Field> fields = new ArrayList<>();
        for (Class<?> c = type; c != null && c != Object.class; c = c.getSuperclass()) {
            for (Field f : c.getDeclaredFields()) {
                if (!Modifier.isStatic(f.getModifiers()) && !f.isSynthetic()) {
                    fields.add(f);
                }
            }
        }
        return fields;
    }

    @Test
    void 每个VO应可无参实例化() throws Exception {
        for (Class<?> voClass : voClasses()) {
            assertNotNull(voClass.getDeclaredConstructor().newInstance(), voClass.getSimpleName());
        }
    }

    @Test
    void 每个字段的setter和getter应往返一致() throws Exception {
        int total = 0;
        for (Class<?> voClass : voClasses()) {
            Object vo = voClass.getDeclaredConstructor().newInstance();
            int checked = 0;
            for (Field field : allFields(voClass)) {
                String suffix = cap(field.getName());
                Method setter;
                try {
                    setter = voClass.getMethod("set" + suffix, field.getType());
                } catch (NoSuchMethodException e) {
                    continue; // 只读别名（如 SysMenuVO#getId）不参与
                }
                Method getter;
                try {
                    getter = voClass.getMethod("get" + suffix);
                } catch (NoSuchMethodException e) {
                    getter = voClass.getMethod("is" + suffix);
                }
                Object value = sample(field.getType());
                setter.invoke(vo, value);
                assertEquals(value, getter.invoke(vo),
                        () -> voClass.getSimpleName() + "." + field.getName() + " 往返不一致");
                checked++;
            }
            assertTrue(checked > 0, voClass.getSimpleName() + " 未找到可往返字段");
            total += checked;
        }
        assertTrue(total >= 100, "往返校验字段数应覆盖所有 VO，实际：" + total);
    }
}
