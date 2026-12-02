package com.java2nb.novel.core.schedule;

import com.java2nb.novel.core.utils.Constants;
import com.java2nb.novel.entity.Book;
import com.java2nb.novel.service.BookService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

import java.util.Collections;
import java.util.List;

import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * 网络图片转存定时任务单元测试。
 *
 * <p>覆盖：无待转存书籍时不调用转存；有书籍时逐本调用转存接口。</p>
 */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class CrawlPicTransScheduleTest {

    @Mock
    private BookService bookService;

    private CrawlPicTransSchedule schedule;

    @BeforeEach
    void setUp() {
        schedule = new CrawlPicTransSchedule(bookService);
    }

    private Book book(Long id, String picUrl) {
        Book book = new Book();
        book.setId(id);
        book.setPicUrl(picUrl);
        return book;
    }

    @Test
    @DisplayName("无网络图片书籍时不做任何转存")
    void transWithEmptyList() {
        when(bookService.queryNetworkPicBooks(eq(Constants.LOCAL_PIC_PREFIX), eq(100)))
            .thenReturn(Collections.emptyList());

        schedule.trans();

        verify(bookService, never()).updateBookPicToLocal(anyString(), org.mockito.ArgumentMatchers.anyLong());
    }

    @Test
    @DisplayName("有网络图片书籍时按本地前缀查询并逐本转存")
    void transWithBooks() {
        List<Book> books = List.of(
            book(1L, "https://img.example.com/a.jpg"),
            book(2L, "https://img.example.com/b.jpg")
        );
        when(bookService.queryNetworkPicBooks(eq(Constants.LOCAL_PIC_PREFIX), eq(100))).thenReturn(books);

        schedule.trans();

        verify(bookService).updateBookPicToLocal("https://img.example.com/a.jpg", 1L);
        verify(bookService).updateBookPicToLocal("https://img.example.com/b.jpg", 2L);
        verify(bookService, times(2)).updateBookPicToLocal(anyString(), org.mockito.ArgumentMatchers.anyLong());
    }

    @Test
    @DisplayName("查询固定使用本地图片前缀与每批 100 条上限")
    void transQueryArguments() {
        when(bookService.queryNetworkPicBooks(anyString(), anyInt())).thenReturn(Collections.emptyList());

        schedule.trans();

        verify(bookService).queryNetworkPicBooks(Constants.LOCAL_PIC_PREFIX, 100);
    }
}
