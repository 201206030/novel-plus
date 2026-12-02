package com.java2nb.novel.service.impl;

import com.java2nb.novel.core.config.AuthorIncomeProperties;
import com.java2nb.novel.entity.Author;
import com.java2nb.novel.entity.AuthorIncome;
import com.java2nb.novel.entity.AuthorIncomeDetail;
import com.java2nb.novel.mapper.*;
import com.java2nb.novel.vo.BookIncomeSummaryVO;
import com.java2nb.novel.vo.IncomeRuleVO;
import io.github.xxyopen.model.page.PageBean;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.math.BigDecimal;
import java.util.Date;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;
import org.mybatis.dynamic.sql.select.render.SelectStatementProvider;
import org.mybatis.dynamic.sql.update.render.UpdateStatementProvider;
import org.mybatis.dynamic.sql.select.CountDSLCompleter;
import org.mybatis.dynamic.sql.select.SelectDSLCompleter;
import org.mybatis.dynamic.sql.update.UpdateDSLCompleter;

/**
 * AuthorServiceImpl 集成测试：覆盖笔名校验、作者查询/注册、收入规则与收入统计的 Mapper 协作。
 */
class AuthorServiceImplIntegrationTest {

    private AuthorMapper authorMapper;
    private AuthorCodeMapper authorCodeMapper;
    private AuthorIncomeDetailMapper authorIncomeDetailMapper;
    private AuthorIncomeMapper authorIncomeMapper;
    private FrontAuthorIncomeDetailMapper frontAuthorIncomeDetailMapper;
    private AuthorIncomeProperties properties;
    private AuthorServiceImpl service;

    @BeforeEach
    void setUp() {
        authorMapper = mock(AuthorMapper.class);
        authorCodeMapper = mock(AuthorCodeMapper.class);
        authorIncomeDetailMapper = mock(AuthorIncomeDetailMapper.class);
        authorIncomeMapper = mock(AuthorIncomeMapper.class);
        frontAuthorIncomeDetailMapper = mock(FrontAuthorIncomeDetailMapper.class);
        properties = new AuthorIncomeProperties();
        properties.setShareProportion(new BigDecimal("0.5"));
        properties.setExchangeProportion(new BigDecimal("0.8"));
        properties.setTaxRate(new BigDecimal("0.2"));
        service = new AuthorServiceImpl(authorMapper, authorCodeMapper, authorIncomeDetailMapper,
            authorIncomeMapper, frontAuthorIncomeDetailMapper, properties);
    }

    @AfterEach
    void tearDown() {
        com.github.pagehelper.PageHelper.clearPage();
    }

    @Test
    void 校验笔名存在时返回true() {
        when(authorMapper.count(any(CountDSLCompleter.class))).thenReturn(1L);
        assertTrue(service.checkPenName("一笔名"));
        verify(authorMapper).count(any(CountDSLCompleter.class));
    }

    @Test
    void 校验笔名不存在时返回false() {
        when(authorMapper.count(any(CountDSLCompleter.class))).thenReturn(0L);
        assertFalse(service.checkPenName("新笔名"));
    }

    @Test
    void 校验笔名排除自身时仍委托MapperCount() {
        when(authorMapper.count(any(CountDSLCompleter.class))).thenReturn(1L);
        assertTrue(service.checkPenName("笔名", 9L));
        verify(authorMapper).count(any(CountDSLCompleter.class));
    }

    @Test
    void 排除ID为空时走无排除校验() {
        when(authorMapper.count(any(CountDSLCompleter.class))).thenReturn(0L);
        assertFalse(service.checkPenName("笔名", null));
        verify(authorMapper).count(any(CountDSLCompleter.class));
    }

    @Test
    void 按用户ID查询作者全部信息未命中返回null() {
        when(authorMapper.selectOne(any(SelectDSLCompleter.class))).thenReturn(Optional.empty());
        assertNull(service.queryAuthorAll(1L));
    }

    @Test
    void 按作者ID查询为null时直接返回null不查库() {
        assertNull(service.queryAuthorById(null));
        verifyNoInteractions(authorMapper);
    }

    @Test
    void 按作者ID查询命中返回作者() {
        Author author = new Author();
        author.setId(3L);
        when(authorMapper.selectByPrimaryKey(3L)).thenReturn(Optional.of(author));
        assertEquals(3L, service.queryAuthorById(3L).getId());
    }

    @Test
    void 更新作者信息委托Mapper() {
        Author form = new Author();
        form.setPenName("新名");
        service.updateAuthorInfo(1L, form);
        verify(authorMapper).update(any(UpdateDSLCompleter.class));
    }

    @Test
    void 收入规则从配置装配() {
        IncomeRuleVO vo = service.incomeRule();
        assertEquals(new BigDecimal("0.5"), vo.getShareProportion());
        assertEquals(new BigDecimal("0.8"), vo.getExchangeProportion());
        assertEquals(new BigDecimal("0.2"), vo.getTaxRate());
    }

    @Test
    void 作品收入汇总委托专用Mapper() {
        Date now = new Date();
        List<BookIncomeSummaryVO> rows = List.of(new BookIncomeSummaryVO());
        when(frontAuthorIncomeDetailMapper.bookIncomeSummary(1L, 2L, now, now)).thenReturn(rows);
        assertEquals(rows, service.bookIncomeSummary(1L, 2L, now, now));
        verify(frontAuthorIncomeDetailMapper).bookIncomeSummary(1L, 2L, now, now);
    }

    @Test
    void 邀请码有效时注册成功并置为已使用() {
        Author author = new Author();
        author.setInviteCode("INVITE");
        when(authorCodeMapper.count(any(CountDSLCompleter.class))).thenReturn(1L);

        String result = service.register(10L, author);

        assertEquals("", result);
        assertEquals(10L, author.getUserId());
        assertNotNull(author.getCreateTime());
        verify(authorMapper).insertSelective(author);
        verify(authorCodeMapper).update(any(UpdateStatementProvider.class));
    }

    @Test
    void 邀请码无效时注册失败不写库() {
        Author author = new Author();
        author.setInviteCode("BAD");
        when(authorCodeMapper.count(any(CountDSLCompleter.class))).thenReturn(0L);

        assertEquals("邀请码无效！", service.register(10L, author));
        verify(authorMapper, never()).insertSelective(any());
        verify(authorCodeMapper, never()).update(any(UpdateStatementProvider.class));
    }

    @Test
    void 判断是否作家委托Count() {
        when(authorMapper.count(any(CountDSLCompleter.class))).thenReturn(1L);
        assertTrue(service.isAuthor(1L));
    }

    @Test
    void 查询作者简要信息返回第一条() {
        Author author = new Author();
        author.setId(7L);
        when(authorMapper.selectMany(any())).thenReturn(List.of(author));
        assertEquals(7L, service.queryAuthor(1L).getId());
    }

    @Test
    void 查询作者简要信息为空时抛出越界异常记录当前行为() {
        when(authorMapper.selectMany(any())).thenReturn(List.of());
        assertThrows(IndexOutOfBoundsException.class, () -> service.queryAuthor(1L));
    }

    @Test
    void 查询作者列表委托Mapper() {
        List<Author> rows = List.of(new Author());
        when(authorMapper.selectMany(any())).thenReturn(rows);
        assertEquals(rows, service.queryAuthorList(5, new Date()));
        verify(authorMapper).selectMany(any());
    }

    @Test
    void 按作品查日统计已存在时返回true() {
        when(authorIncomeDetailMapper.selectMany(any())).thenReturn(List.of(new AuthorIncomeDetail()));
        assertTrue(service.queryIsStatisticsDaily(1L, new Date()));
    }

    @Test
    void 按作者作品查日统计不存在时返回false() {
        when(authorIncomeDetailMapper.selectMany(any())).thenReturn(List.of());
        assertFalse(service.queryIsStatisticsDaily(1L, 2L, new Date()));
    }

    @Test
    void 保存日统计委托Mapper() {
        AuthorIncomeDetail detail = new AuthorIncomeDetail();
        service.saveDailyIncomeSta(detail);
        verify(authorIncomeDetailMapper).insertSelective(detail);
    }

    @Test
    void 按作品查月统计已存在时返回true() {
        when(authorIncomeMapper.selectMany(any())).thenReturn(List.of(new AuthorIncome()));
        assertTrue(service.queryIsStatisticsMonth(1L, new Date()));
    }

    @Test
    void 按作者作品查月统计不存在时返回false() {
        when(authorIncomeMapper.selectMany(any())).thenReturn(List.of());
        assertFalse(service.queryIsStatisticsMonth(1L, 2L, new Date()));
    }

    @Test
    void 查询总收入委托统计Mapper() {
        when(authorIncomeDetailMapper.selectStatistic(any())).thenReturn(888L);
        assertEquals(888L, service.queryTotalAccount(1L, 2L, new Date(), new Date()));
        verify(authorIncomeDetailMapper).selectStatistic(any());
    }

    @Test
    void 保存月统计委托Mapper() {
        AuthorIncome income = new AuthorIncome();
        service.saveAuthorIncomeSta(income);
        verify(authorIncomeMapper).insertSelective(income);
    }

    @Test
    void 日收入分页返回Mapper数据() {
        when(authorIncomeDetailMapper.selectMany(any())).thenReturn(List.of(new AuthorIncomeDetail()));
        PageBean<AuthorIncomeDetail> page = service.listIncomeDailyByPage(1, 10, 1L, 2L, new Date(), new Date());
        assertNotNull(page);
        assertEquals(1, page.getList().size());
    }

    @Test
    void 月收入分页返回Mapper数据() {
        when(authorIncomeMapper.selectMany(any())).thenReturn(List.of(new AuthorIncome()));
        PageBean<AuthorIncome> page = service.listIncomeMonthByPage(1, 10, 1L, 2L);
        assertNotNull(page);
        assertEquals(1, page.getList().size());
    }
}
