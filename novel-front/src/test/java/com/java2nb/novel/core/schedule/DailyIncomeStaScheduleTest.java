package com.java2nb.novel.core.schedule;

import com.java2nb.novel.entity.Author;
import com.java2nb.novel.entity.AuthorIncomeDetail;
import com.java2nb.novel.entity.Book;
import com.java2nb.novel.service.AuthorService;
import com.java2nb.novel.service.BookService;
import com.java2nb.novel.service.UserService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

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
 * 作家日收入统计任务单元测试。
 *
 * <p>覆盖：分页循环条件、单作品统计入库、已统计跳过、订阅人数为 0 时不查订阅次数/总额、
 * 作家汇总数据入库条件。</p>
 */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class DailyIncomeStaScheduleTest {

    @Mock
    private AuthorService authorService;

    @Mock
    private UserService userService;

    @Mock
    private BookService bookService;

    private DailyIncomeStaSchedule schedule;

    @BeforeEach
    void setUp() {
        schedule = new DailyIncomeStaSchedule(authorService, userService, bookService);
    }

    private Author author(Long id, Long userId, Date createTime) {
        Author author = new Author();
        author.setId(id);
        author.setUserId(userId);
        author.setCreateTime(createTime);
        return author;
    }

    private Book book(Long id) {
        Book book = new Book();
        book.setId(id);
        return book;
    }

    @Test
    @DisplayName("订阅人数大于0时，逐作品写入统计并按作品+作家两级汇总入库")
    void statisticsWithBuyMember() {
        Author author = author(7L, 11L, new Date());
        when(authorService.queryAuthorList(anyInt(), any(Date.class)))
            .thenReturn(Collections.singletonList(author))
            .thenReturn(Collections.emptyList());
        when(bookService.queryBookList(7L)).thenReturn(Collections.singletonList(book(100L)));
        when(userService.queryBuyMember(eq(100L), any(Date.class), any(Date.class))).thenReturn(3);
        when(userService.queryBuyCount(eq(100L), any(Date.class), any(Date.class))).thenReturn(30);
        when(userService.queryBuyAccount(eq(100L), any(Date.class), any(Date.class))).thenReturn(300);
        when(authorService.queryIsStatisticsDaily(eq(100L), any(Date.class))).thenReturn(false);
        when(authorService.queryIsStatisticsDaily(eq(7L), eq(0L), any(Date.class))).thenReturn(false);
        when(userService.queryBuyTotalMember(any(), any(Date.class), any(Date.class))).thenReturn(3);

        schedule.statistics();

        ArgumentCaptor<AuthorIncomeDetail> captor = ArgumentCaptor.forClass(AuthorIncomeDetail.class);
        verify(authorService, times(2)).saveDailyIncomeSta(captor.capture());
        List<AuthorIncomeDetail> saved = captor.getAllValues();

        AuthorIncomeDetail bookDetail = saved.get(0);
        assertThat(bookDetail.getAuthorId()).isEqualTo(7L);
        assertThat(bookDetail.getUserId()).isEqualTo(11L);
        assertThat(bookDetail.getBookId()).isEqualTo(100L);
        assertThat(bookDetail.getIncomeNumber()).isEqualTo(3);
        assertThat(bookDetail.getIncomeCount()).isEqualTo(30);
        assertThat(bookDetail.getIncomeAccount()).isEqualTo(300);
        assertThat(bookDetail.getIncomeDate()).isNotNull();
        assertThat(bookDetail.getCreateTime()).isNotNull();

        AuthorIncomeDetail authorDetail = saved.get(1);
        assertThat(authorDetail.getBookId()).isEqualTo(0L);
        assertThat(authorDetail.getIncomeNumber()).isEqualTo(3);
        assertThat(authorDetail.getIncomeCount()).isEqualTo(30);
        assertThat(authorDetail.getIncomeAccount()).isEqualTo(300);
    }

    @Test
    @DisplayName("订阅人数为0时不查询订阅次数与总额，统计记录金额为0")
    void statisticsWithoutBuyMember() {
        Author author = author(7L, 11L, new Date());
        when(authorService.queryAuthorList(anyInt(), any(Date.class)))
            .thenReturn(Collections.singletonList(author))
            .thenReturn(Collections.emptyList());
        when(bookService.queryBookList(7L)).thenReturn(Collections.singletonList(book(100L)));
        when(userService.queryBuyMember(eq(100L), any(Date.class), any(Date.class))).thenReturn(0);
        when(authorService.queryIsStatisticsDaily(eq(100L), any(Date.class))).thenReturn(false);
        when(authorService.queryIsStatisticsDaily(eq(7L), eq(0L), any(Date.class))).thenReturn(false);

        schedule.statistics();

        verify(userService, never()).queryBuyCount(anyLong(), any(Date.class), any(Date.class));
        verify(userService, never()).queryBuyAccount(anyLong(), any(Date.class), any(Date.class));
        // 总订阅次数为0，不应查询总订阅人数
        verify(userService, never()).queryBuyTotalMember(any(), any(Date.class), any(Date.class));

        ArgumentCaptor<AuthorIncomeDetail> captor = ArgumentCaptor.forClass(AuthorIncomeDetail.class);
        verify(authorService, times(2)).saveDailyIncomeSta(captor.capture());
        assertThat(captor.getAllValues()).allSatisfy(detail -> {
            assertThat(detail.getIncomeNumber()).isZero();
            assertThat(detail.getIncomeCount()).isZero();
            assertThat(detail.getIncomeAccount()).isZero();
        });
    }

    @Test
    @DisplayName("作品与作家汇总均已统计入库时不再重复写入")
    void statisticsSkipWhenAlreadySaved() {
        Author author = author(7L, 11L, new Date());
        when(authorService.queryAuthorList(anyInt(), any(Date.class)))
            .thenReturn(Collections.singletonList(author))
            .thenReturn(Collections.emptyList());
        when(bookService.queryBookList(7L)).thenReturn(Collections.singletonList(book(100L)));
        when(userService.queryBuyMember(eq(100L), any(Date.class), any(Date.class))).thenReturn(2);
        when(userService.queryBuyCount(eq(100L), any(Date.class), any(Date.class))).thenReturn(2);
        when(userService.queryBuyAccount(eq(100L), any(Date.class), any(Date.class))).thenReturn(20);
        when(authorService.queryIsStatisticsDaily(eq(100L), any(Date.class))).thenReturn(true);
        when(authorService.queryIsStatisticsDaily(eq(7L), eq(0L), any(Date.class))).thenReturn(true);

        schedule.statistics();

        verify(authorService, never()).saveDailyIncomeSta(any(AuthorIncomeDetail.class));
        // 汇总已入库时整段统计逻辑被跳过，不再查询总订阅人数
        verify(userService, never()).queryBuyTotalMember(any(), any(Date.class), any(Date.class));
    }

    @Test
    @DisplayName("一次查出满页（10条）作家时继续查询下一页，直到不足一页为止")
    void statisticsLoopUntilLessThanPageSize() {
        List<Author> fullPage = new ArrayList<>();
        for (long i = 1; i <= 10; i++) {
            fullPage.add(author(i, i * 100, new Date()));
        }
        when(authorService.queryAuthorList(anyInt(), any(Date.class)))
            .thenReturn(fullPage)
            .thenReturn(Collections.emptyList());
        when(bookService.queryBookList(anyLong())).thenReturn(Collections.emptyList());
        when(authorService.queryIsStatisticsDaily(anyLong(), eq(0L), any(Date.class))).thenReturn(true);

        schedule.statistics();

        verify(authorService, times(2)).queryAuthorList(anyInt(), any(Date.class));
    }

    @Test
    @DisplayName("无作品作家：不查作品统计，仅按作家汇总（总订阅为0）")
    void statisticsAuthorWithoutBooks() {
        Author author = author(7L, 11L, new Date());
        when(authorService.queryAuthorList(anyInt(), any(Date.class)))
            .thenReturn(Collections.singletonList(author))
            .thenReturn(Collections.emptyList());
        when(bookService.queryBookList(7L)).thenReturn(Collections.emptyList());
        when(authorService.queryIsStatisticsDaily(eq(7L), eq(0L), any(Date.class))).thenReturn(false);

        schedule.statistics();

        verify(userService, never()).queryBuyMember(anyLong(), any(Date.class), any(Date.class));
        ArgumentCaptor<AuthorIncomeDetail> captor = ArgumentCaptor.forClass(AuthorIncomeDetail.class);
        verify(authorService).saveDailyIncomeSta(captor.capture());
        assertThat(captor.getValue().getBookId()).isZero();
        assertThat(captor.getValue().getIncomeCount()).isZero();
    }
}
