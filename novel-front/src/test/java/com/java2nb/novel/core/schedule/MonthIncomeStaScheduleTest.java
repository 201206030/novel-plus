package com.java2nb.novel.core.schedule;

import com.java2nb.novel.core.config.AuthorIncomeProperties;
import com.java2nb.novel.entity.Author;
import com.java2nb.novel.entity.AuthorIncome;
import com.java2nb.novel.entity.Book;
import com.java2nb.novel.service.AuthorService;
import com.java2nb.novel.service.BookService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Date;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * 作家月收入统计任务单元测试。
 *
 * <p>覆盖：分成/汇率/税率换算、月收入为 0 不入库、已统计跳过、作家汇总入库、空收入兜底。</p>
 */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class MonthIncomeStaScheduleTest {

    @Mock
    private AuthorService authorService;

    @Mock
    private BookService bookService;

    private MonthIncomeStaSchedule schedule;

    private AuthorIncomeProperties properties;

    @BeforeEach
    void setUp() {
        properties = new AuthorIncomeProperties();
        properties.setShareProportion(new BigDecimal("0.5"));
        properties.setExchangeProportion(new BigDecimal("0.01"));
        properties.setTaxRate(new BigDecimal("0.8"));
        schedule = new MonthIncomeStaSchedule(authorService, bookService, properties);
    }

    private Author author(Long id, Long userId) {
        Author author = new Author();
        author.setId(id);
        author.setUserId(userId);
        author.setCreateTime(new Date());
        return author;
    }

    private Book book(Long id) {
        Book book = new Book();
        book.setId(id);
        return book;
    }

    @Test
    @DisplayName("按分成比例/汇率换算税前税后收入并分作品入库")
    void statisticsSaveBookIncome() {
        when(authorService.queryAuthorList(anyInt(), any(Date.class)))
            .thenReturn(Collections.singletonList(author(7L, 11L)))
            .thenReturn(Collections.emptyList());
        when(bookService.queryBookList(7L)).thenReturn(Collections.singletonList(book(100L)));
        when(authorService.queryTotalAccount(eq(11L), eq(100L), any(Date.class), any(Date.class)))
            .thenReturn(1000L);
        when(authorService.queryIsStatisticsMonth(eq(100L), any(Date.class))).thenReturn(false);
        when(authorService.queryIsStatisticsMonth(eq(7L), eq(0L), any(Date.class))).thenReturn(false);

        schedule.statistics();

        // 1000 * 0.5 = 500 -> * 0.01 * 100 = 500
        // 税后: 500 * 0.8 * 0.01 * 100 = 400
        ArgumentCaptor<AuthorIncome> captor = ArgumentCaptor.forClass(AuthorIncome.class);
        verify(authorService, times(2)).saveAuthorIncomeSta(captor.capture());
        List<AuthorIncome> saved = captor.getAllValues();

        assertThat(saved.get(0).getBookId()).isEqualTo(100L);
        assertThat(saved.get(0).getAuthorId()).isEqualTo(7L);
        assertThat(saved.get(0).getUserId()).isEqualTo(11L);
        assertThat(saved.get(0).getPreTaxIncome()).isEqualTo(500L);
        assertThat(saved.get(0).getAfterTaxIncome()).isEqualTo(400L);
        assertThat(saved.get(0).getIncomeMonth()).isNotNull();
        assertThat(saved.get(0).getCreateTime()).isNotNull();

        assertThat(saved.get(1).getBookId()).isZero();
        assertThat(saved.get(1).getPreTaxIncome()).isEqualTo(500L);
        assertThat(saved.get(1).getAfterTaxIncome()).isEqualTo(400L);
    }

    @Test
    @DisplayName("月收入为0时不写入任何统计")
    void statisticsSkipZeroIncome() {
        when(authorService.queryAuthorList(anyInt(), any(Date.class)))
            .thenReturn(Collections.singletonList(author(7L, 11L)))
            .thenReturn(Collections.emptyList());
        when(bookService.queryBookList(7L)).thenReturn(Collections.singletonList(book(100L)));
        when(authorService.queryTotalAccount(eq(11L), eq(100L), any(Date.class), any(Date.class)))
            .thenReturn(0L);

        schedule.statistics();

        verify(authorService, never()).saveAuthorIncomeSta(any(AuthorIncome.class));
    }

    @Test
    @DisplayName("queryTotalAccount 返回 null 时按 0 处理，不抛异常")
    void statisticsNullAccountTreatedAsZero() {
        when(authorService.queryAuthorList(anyInt(), any(Date.class)))
            .thenReturn(Collections.singletonList(author(7L, 11L)))
            .thenReturn(Collections.emptyList());
        when(bookService.queryBookList(7L)).thenReturn(Collections.singletonList(book(100L)));
        when(authorService.queryTotalAccount(eq(11L), eq(100L), any(Date.class), any(Date.class)))
            .thenReturn(null);

        schedule.statistics();

        verify(authorService, never()).saveAuthorIncomeSta(any(AuthorIncome.class));
    }

    @Test
    @DisplayName("作品月收入已统计入库时跳过，但作家汇总仍可入库")
    void statisticsSkipBookButSaveAuthorTotal() {
        when(authorService.queryAuthorList(anyInt(), any(Date.class)))
            .thenReturn(Collections.singletonList(author(7L, 11L)))
            .thenReturn(Collections.emptyList());
        when(bookService.queryBookList(7L)).thenReturn(Collections.singletonList(book(100L)));
        when(authorService.queryTotalAccount(eq(11L), eq(100L), any(Date.class), any(Date.class)))
            .thenReturn(1000L);
        when(authorService.queryIsStatisticsMonth(eq(100L), any(Date.class))).thenReturn(true);
        when(authorService.queryIsStatisticsMonth(eq(7L), eq(0L), any(Date.class))).thenReturn(false);

        schedule.statistics();

        ArgumentCaptor<AuthorIncome> captor = ArgumentCaptor.forClass(AuthorIncome.class);
        verify(authorService).saveAuthorIncomeSta(captor.capture());
        assertThat(captor.getValue().getBookId()).isZero();
    }

    @Test
    @DisplayName("作家汇总已统计入库时不再重复写入")
    void statisticsSkipAuthorTotal() {
        when(authorService.queryAuthorList(anyInt(), any(Date.class)))
            .thenReturn(Collections.singletonList(author(7L, 11L)))
            .thenReturn(Collections.emptyList());
        when(bookService.queryBookList(7L)).thenReturn(Collections.singletonList(book(100L)));
        when(authorService.queryTotalAccount(eq(11L), eq(100L), any(Date.class), any(Date.class)))
            .thenReturn(1000L);
        when(authorService.queryIsStatisticsMonth(eq(100L), any(Date.class))).thenReturn(true);
        when(authorService.queryIsStatisticsMonth(eq(7L), eq(0L), any(Date.class))).thenReturn(true);

        schedule.statistics();

        verify(authorService, never()).saveAuthorIncomeSta(any(AuthorIncome.class));
    }

    @Test
    @DisplayName("多作品收入累加后写入作家汇总")
    void statisticsSumMultipleBooks() {
        when(authorService.queryAuthorList(anyInt(), any(Date.class)))
            .thenReturn(Collections.singletonList(author(7L, 11L)))
            .thenReturn(Collections.emptyList());
        when(bookService.queryBookList(7L)).thenReturn(List.of(book(100L), book(101L)));
        when(authorService.queryTotalAccount(eq(11L), eq(100L), any(Date.class), any(Date.class)))
            .thenReturn(1000L);
        when(authorService.queryTotalAccount(eq(11L), eq(101L), any(Date.class), any(Date.class)))
            .thenReturn(2000L);
        when(authorService.queryIsStatisticsMonth(anyLong(), any(Date.class))).thenReturn(true);
        when(authorService.queryIsStatisticsMonth(eq(7L), eq(0L), any(Date.class))).thenReturn(false);

        schedule.statistics();

        ArgumentCaptor<AuthorIncome> captor = ArgumentCaptor.forClass(AuthorIncome.class);
        verify(authorService).saveAuthorIncomeSta(captor.capture());
        // 1000+2000 = 3000 -> *0.5 = 1500 -> *0.01*100 = 1500
        assertThat(captor.getValue().getPreTaxIncome()).isEqualTo(1500L);
        assertThat(captor.getValue().getAfterTaxIncome()).isEqualTo(1200L);
    }

    @Test
    @DisplayName("满页作家时继续翻页查询")
    void statisticsLoopUntilLessThanPageSize() {
        List<Author> fullPage = new ArrayList<>();
        for (long i = 1; i <= 10; i++) {
            fullPage.add(author(i, i * 100));
        }
        when(authorService.queryAuthorList(anyInt(), any(Date.class)))
            .thenReturn(fullPage)
            .thenReturn(Collections.emptyList());
        when(bookService.queryBookList(anyLong())).thenReturn(Collections.emptyList());

        schedule.statistics();

        verify(authorService, times(2)).queryAuthorList(anyInt(), any(Date.class));
        verify(authorService, never()).saveAuthorIncomeSta(any(AuthorIncome.class));
    }
}
