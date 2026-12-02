package com.java2nb.novel.core.crawl;

import com.java2nb.novel.entity.BookContent;
import com.java2nb.novel.entity.BookIndex;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * ChapterBean 数据封装测试
 */
class ChapterBeanTest {

    @Test
    void 默认应为空() {
        ChapterBean bean = new ChapterBean();
        assertNull(bean.getBookIndexList());
        assertNull(bean.getBookContentList());
    }

    @Test
    void getter与setter应往返一致() {
        ChapterBean bean = new ChapterBean();
        List<BookIndex> indexes = new ArrayList<>();
        List<BookContent> contents = new ArrayList<>();
        BookIndex index = new BookIndex();
        index.setIndexName("第一章");
        indexes.add(index);
        BookContent content = new BookContent();
        content.setContent("正文");
        contents.add(content);

        bean.setBookIndexList(indexes);
        bean.setBookContentList(contents);

        assertSame(indexes, bean.getBookIndexList());
        assertSame(contents, bean.getBookContentList());
        assertEquals("第一章", bean.getBookIndexList().get(0).getIndexName());
        assertEquals("正文", bean.getBookContentList().get(0).getContent());
    }

    @Test
    void equals与hashCode应基于字段值() {
        ChapterBean a = new ChapterBean();
        ChapterBean b = new ChapterBean();
        a.setBookIndexList(new ArrayList<>());
        b.setBookIndexList(new ArrayList<>());
        assertEquals(a, b);
        assertEquals(a.hashCode(), b.hashCode());

        b.setBookContentList(new ArrayList<>());
        assertNotEquals(a, b);
        assertTrue(a.toString().contains("bookIndexList"));
    }
}
