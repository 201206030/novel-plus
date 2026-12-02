package com.java2nb.novel.core.crawl;

import com.java2nb.novel.entity.Book;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * 爬虫处理器函数式接口契约测试
 */
class CrawlHandlerTest {

    @Test
    void 小说处理器应传递书籍对象() throws InterruptedException {
        AtomicReference<Book> captured = new AtomicReference<>();
        CrawlBookHandler handler = captured::set;
        Book book = new Book();
        book.setId(1L);

        handler.handle(book);

        assertSame(book, captured.get());
    }

    @Test
    void 小说处理器应允许抛出中断异常() {
        CrawlBookHandler handler = book -> {
            throw new InterruptedException("stop");
        };
        assertThrows(InterruptedException.class, () -> handler.handle(new Book()));
    }

    @Test
    void 章节处理器应传递章节数据() {
        AtomicReference<ChapterBean> captured = new AtomicReference<>();
        CrawlBookChapterHandler handler = captured::set;
        ChapterBean bean = new ChapterBean();
        bean.setBookIndexList(List.of());

        handler.handle(bean);

        assertSame(bean, captured.get());
        assertTrue(captured.get().getBookIndexList().isEmpty());
    }
}
