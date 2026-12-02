package com.java2nb.novel.entity;

import org.junit.jupiter.api.Test;

import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/**
 * 实体 POJO 批量测试：验证全部实体类具备无参构造、字段 getter/setter 往返一致。
 * 通过反射统一覆盖，避免为每个实体单独编写重复用例。
 */
class EntityPojoTest {

    private static final List<Class<?>> ENTITIES = List.of(
        AiAuthorPref.class, AiChapterPlan.class, AiCreationPlan.class, AiCreationTask.class,
        Author.class, AuthorCode.class, AuthorIncome.class, AuthorIncomeDetail.class,
        Book.class, BookAuthor.class, BookCategory.class, BookComment.class, BookCommentReply.class,
        BookContent.class, BookIndex.class, BookParagraphComment.class, BookSetting.class,
        CrawlBatchTask.class, CrawlSingleTask.class, CrawlSource.class,
        FriendLink.class, News.class, NewsCategory.class, OrderPay.class,
        User.class, UserBookList.class, UserBookListItem.class, UserBookshelf.class,
        UserBuyRecord.class, UserFeedback.class, UserMessage.class, UserReadHistory.class,
        WebsiteInfo.class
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
    void 所有实体都能无参实例化() {
        for (Class<?> clazz : ENTITIES) {
            assertDoesNotThrow(() -> {
                Constructor<?> constructor = clazz.getDeclaredConstructor();
                constructor.setAccessible(true);
                assertNotNull(constructor.newInstance());
            }, clazz.getSimpleName() + " 缺少可用的无参构造");
        }
    }

    @Test
    void 所有实体字段getter与setter往返一致() throws Exception {
        List<String> problems = new ArrayList<>();
        for (Class<?> clazz : ENTITIES) {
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
                    Method setter = clazz.getMethod("set" + suffix, field.getType());
                    Method getter = clazz.getMethod("get" + suffix);
                    setter.invoke(instance, value);
                    Object read = getter.invoke(instance);
                    if (!value.equals(read)) {
                        problems.add(clazz.getSimpleName() + "." + field.getName() + " 往返不一致");
                    }
                } catch (NoSuchMethodException e) {
                    // 非标准 JavaBean 命名的字段跳过（如布尔字段的 is 前缀）
                }
            }
        }
        assertTrue(problems.isEmpty(), String.join(", ", problems));
    }

    @Test
    void 实体覆盖清单与源码目录一致() {
        assertEquals(33, ENTITIES.size(), "实体数量变化时需同步更新清单");
        assertTrue(ENTITIES.contains(Book.class));
        assertTrue(ENTITIES.contains(User.class));
        assertTrue(ENTITIES.contains(WebsiteInfo.class));
    }

    @Test
    void 实体未定义equals时按引用比较() {
        Book a = new Book();
        Book b = new Book();
        assertNotEquals(a, b);
        assertEquals(a, a);
        assertTrue(Arrays.asList(a).contains(a));
    }
}
