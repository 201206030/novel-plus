package com.java2nb.novel.service.impl;

import com.java2nb.novel.core.crawl.CrawlParser;
import com.java2nb.novel.core.enums.ResponseStatus;
import com.java2nb.novel.entity.CrawlSingleTask;
import com.java2nb.novel.entity.CrawlSource;
import com.java2nb.novel.mapper.CrawlSingleTaskMapper;
import com.java2nb.novel.mapper.CrawlSourceMapper;
import com.java2nb.novel.service.BookService;
import com.java2nb.novel.utils.Constants;
import com.java2nb.novel.utils.CrawlHttpClient;
import io.github.xxyopen.web.exception.BusinessException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import org.mybatis.dynamic.sql.delete.DeleteDSLCompleter;

/**
 * CrawlServiceImpl 爬虫源与单本任务管理测试
 */
class CrawlServiceImplTest {

    private CrawlParser crawlParser;
    private CrawlSourceMapper sourceMapper;
    private CrawlSingleTaskMapper taskMapper;
    private BookService bookService;
    private CrawlServiceImpl service;

    @SuppressWarnings("unchecked")
    @BeforeEach
    void setUp() {
        crawlParser = mock(CrawlParser.class);
        sourceMapper = mock(CrawlSourceMapper.class);
        taskMapper = mock(CrawlSingleTaskMapper.class);
        bookService = mock(BookService.class);
        service = new CrawlServiceImpl(crawlParser, sourceMapper, taskMapper, bookService,
            mock(CrawlHttpClient.class));
    }

    private Map<Integer, Byte> statusMap() {
        return (Map<Integer, Byte>) ReflectionTestUtils.getField(service, "crawlSourceStatusMap");
    }

    @Test
    void 新增爬虫源应填充默认来源和时间() {
        CrawlSource source = new CrawlSource();
        source.setSourceName("新源");

        service.addCrawlSource(source);

        assertEquals(Constants.DEFAULT_SOURCE_FROM, source.getSourceFrom());
        assertNotNull(source.getCreateTime());
        assertNotNull(source.getUpdateTime());
        verify(sourceMapper).insertSelective(source);
    }

    @Test
    void 更新爬虫源为空ID或不存在的记录应忽略() {
        CrawlSource source = new CrawlSource();
        service.updateCrawlSource(source);
        verify(sourceMapper, never()).updateByPrimaryKey(any());

        source.setId(1);
        when(sourceMapper.selectByPrimaryKey(1)).thenReturn(Optional.empty());
        service.updateCrawlSource(source);
        verify(sourceMapper, never()).updateByPrimaryKey(any());
    }

    @Test
    void 更新运行中的爬虫源应先停止并保留原来源() {
        CrawlSource stored = new CrawlSource();
        stored.setId(2);
        stored.setSourceStatus((byte) 1);
        stored.setSourceFrom("原来源");
        when(sourceMapper.selectByPrimaryKey(2)).thenReturn(Optional.of(stored));
        CrawlSource update = new CrawlSource();
        update.setId(2);
        update.setSourceName("新名称");
        update.setCrawlRule("{}");

        service.updateCrawlSource(update);

        assertEquals((byte) 0, statusMap().get(2));
        assertEquals("新名称", stored.getSourceName());
        assertEquals("{}", stored.getCrawlRule());
        assertEquals("原来源", stored.getSourceFrom());
        assertNotNull(stored.getUpdateTime());
        verify(sourceMapper).updateByPrimaryKey(stored);
    }

    @Test
    void 删除不存在的爬虫源应报错() {
        when(sourceMapper.selectByPrimaryKey(99)).thenReturn(Optional.empty());
        assertEquals(ResponseStatus.CRAWL_SOURCE_NOT_EXISTS.getCode(),
            assertThrows(BusinessException.class, () -> service.delCrawlSource(99)).getResultCode().getCode());
    }

    @Test
    void 删除运行中的爬虫源应报错() {
        CrawlSource source = new CrawlSource();
        source.setId(3);
        when(sourceMapper.selectByPrimaryKey(3)).thenReturn(Optional.of(source));
        statusMap().put(3, (byte) 1);

        assertEquals(ResponseStatus.CRAWL_SOURCE_RUNNING.getCode(),
            assertThrows(BusinessException.class, () -> service.delCrawlSource(3)).getResultCode().getCode());
    }

    @Test
    void 删除已停止的爬虫源应清理关联任务() {
        CrawlSource source = new CrawlSource();
        source.setId(4);
        when(sourceMapper.selectByPrimaryKey(4)).thenReturn(Optional.of(source));
        statusMap().put(4, (byte) 0);

        service.delCrawlSource(4);

        verify(taskMapper).delete(any(DeleteDSLCompleter.class));
        verify(sourceMapper).deleteByPrimaryKey(4);
        assertEquals(false, statusMap().containsKey(4));
    }

    @Test
    void 新增单本任务已存在同名小说应报错() {
        CrawlSingleTask task = new CrawlSingleTask();
        task.setBookName("书名");
        task.setAuthorName("作者");
        when(bookService.queryIsExistByBookNameAndAuthorName("书名", "作者")).thenReturn(true);

        assertEquals(ResponseStatus.BOOK_EXISTS.getCode(),
            assertThrows(BusinessException.class, () -> service.addCrawlSingleTask(task)).getResultCode().getCode());
    }

    @Test
    void 新增单本任务应设置创建时间() {
        CrawlSingleTask task = new CrawlSingleTask();
        task.setBookName("书名2");
        when(bookService.queryIsExistByBookNameAndAuthorName("书名2", null)).thenReturn(false);

        service.addCrawlSingleTask(task);

        assertNotNull(task.getCreateTime());
        verify(taskMapper).insertSelective(task);
    }

    @Test
    void 任务进度无记录时返回零() {
        assertEquals(0, service.getTaskProgress(7L));
        when(crawlParser.getCrawlTaskProgress(7L)).thenReturn(5);
        assertEquals(5, service.getTaskProgress(7L));
    }

    @Test
    void 采集成功应累加次数并记录章节数() {
        CrawlSingleTask task = new CrawlSingleTask();
        task.setId(8L);
        task.setExcCount((byte) 0);
        when(crawlParser.getCrawlTaskProgress(8L)).thenReturn(12);

        service.updateCrawlSingleTask(task, (byte) 1);

        assertEquals((byte) 1, task.getExcCount());
        assertEquals((byte) 1, task.getTaskStatus());
        assertEquals(12, task.getCrawlChapters());
        verify(taskMapper).updateByPrimaryKeySelective(task);
        verify(crawlParser).removeCrawlTaskProgress(8L);
    }

    @Test
    void 采集失败五次后应停止重试() {
        CrawlSingleTask task = new CrawlSingleTask();
        task.setId(9L);
        task.setExcCount((byte) 4);
        task.setTaskStatus((byte) 2);

        service.updateCrawlSingleTask(task, (byte) 2);

        assertEquals((byte) 5, task.getExcCount());
        assertEquals((byte) 2, task.getTaskStatus());
    }

    @Test
    void 空分类规则应直接返回不发起请求() throws Exception {
        service.parseBookList(1, "  ", new com.java2nb.novel.core.crawl.RuleBean(), 1);
        verify(crawlParser, never()).parseBook(any(), any(), any());
    }

    @Test
    void 更新状态与查询状态应委托mapper() {
        service.updateCrawlSourceStatus(10, (byte) 1);
        verify(sourceMapper).updateByPrimaryKeySelective(any(CrawlSource.class));

        when(sourceMapper.selectMany(any())).thenReturn(java.util.List.of(new CrawlSource()));
        assertEquals(1, service.queryCrawlSourceByStatus((byte) 1).size());
    }
}
