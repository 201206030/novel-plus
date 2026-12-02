package com.java2nb.novel.core.schedule;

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
import java.util.Date;
import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * 定时章节自动发布任务单元测试。
 *
 * <p>覆盖：无到期章节不发布；逐条发布；单条失败不影响后续章节。</p>
 */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class IndexPublishScheduleTest {

    @Mock
    private BookService bookService;

    private IndexPublishSchedule schedule;

    @BeforeEach
    void setUp() {
        schedule = new IndexPublishSchedule(bookService);
    }

    @Test
    @DisplayName("无到期章节时不调用发布")
    void publishWithNoDueChapter() {
        when(bookService.queryDueScheduledIndexIds(any(Date.class), eq(50)))
            .thenReturn(Collections.emptyList());

        schedule.publishDueChapters();

        verify(bookService, never()).publishIndex(org.mockito.ArgumentMatchers.anyLong(), any());
    }

    @Test
    @DisplayName("逐条发布到期章节，authorId 传 null")
    void publishEachDueChapter() {
        when(bookService.queryDueScheduledIndexIds(any(Date.class), eq(50)))
            .thenReturn(List.of(11L, 12L));

        schedule.publishDueChapters();

        verify(bookService).publishIndex(eq(11L), isNull());
        verify(bookService).publishIndex(eq(12L), isNull());
    }

    @Test
    @DisplayName("单条发布异常被捕获，不影响后续章节发布")
    void publishContinueOnError() {
        when(bookService.queryDueScheduledIndexIds(any(Date.class), eq(50)))
            .thenReturn(List.of(11L, 12L, 13L));
        doThrow(new RuntimeException("boom")).when(bookService).publishIndex(eq(11L), isNull());

        schedule.publishDueChapters();

        verify(bookService, times(3)).publishIndex(org.mockito.ArgumentMatchers.anyLong(), any());
        verify(bookService).publishIndex(eq(12L), isNull());
        verify(bookService).publishIndex(eq(13L), isNull());
    }

    @Test
    @DisplayName("扫描固定传当前时间与每批 50 条上限")
    void publishQueryArguments() {
        when(bookService.queryDueScheduledIndexIds(any(Date.class), eq(50)))
            .thenReturn(Collections.emptyList());

        schedule.publishDueChapters();

        verify(bookService).queryDueScheduledIndexIds(any(Date.class), eq(50));
    }
}
