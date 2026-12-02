package com.java2nb.novel.service.impl;

import com.java2nb.novel.core.cache.CacheKey;
import com.java2nb.novel.core.cache.CacheService;
import com.java2nb.novel.entity.News;
import com.java2nb.novel.mapper.FrontNewsMapper;
import io.github.xxyopen.model.page.PageBean;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.Date;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

/**
 * NewsServiceImpl 集成测试：验证首页新闻缓存的命中/回源、新闻详情、分页与阅读量更新。
 */
class NewsServiceImplIntegrationTest {

    private FrontNewsMapper mapper;
    private CacheService cacheService;
    private NewsServiceImpl service;

    @BeforeEach
    void setUp() {
        mapper = mock(FrontNewsMapper.class);
        cacheService = mock(CacheService.class);
        service = new NewsServiceImpl(mapper, cacheService);
    }

    @AfterEach
    void tearDown() {
        com.github.pagehelper.PageHelper.clearPage();
    }

    private News news(Long id, String title) {
        News n = new News();
        n.setId(id);
        n.setTitle(title);
        n.setCreateTime(new Date());
        return n;
    }

    @Test
    void 首页新闻缓存命中直接返回不查库() {
        List<News> cached = List.of(news(1L, "缓存新闻"));
        when(cacheService.getList(CacheKey.INDEX_NEWS_KEY, News.class)).thenReturn(cached);

        List<News> result = service.listIndexNews();

        assertEquals(cached, result);
        verify(cacheService).getList(CacheKey.INDEX_NEWS_KEY, News.class);
        verifyNoInteractions(mapper);
        verify(cacheService, never()).setObject(anyString(), any(), anyLong());
    }

    @Test
    void 缓存未命中回源数据库并回填有效期12小时() {
        when(cacheService.getList(CacheKey.INDEX_NEWS_KEY, News.class)).thenReturn(List.of());
        List<News> fromDb = List.of(news(2L, "DB新闻"));
        when(mapper.selectMany(any())).thenReturn(fromDb);

        List<News> result = service.listIndexNews();

        assertEquals(1, result.size());
        assertEquals("DB新闻", result.get(0).getTitle());
        verify(mapper).selectMany(any());
        verify(cacheService).setObject(eq(CacheKey.INDEX_NEWS_KEY), eq(fromDb), eq(60L * 60 * 12));
    }

    @Test
    void 缓存为null时回源数据库() {
        when(cacheService.getList(CacheKey.INDEX_NEWS_KEY, News.class)).thenReturn(null);
        when(mapper.selectMany(any())).thenReturn(List.of(news(3L, "回源新闻")));

        List<News> result = service.listIndexNews();

        assertEquals(1, result.size());
        verify(mapper).selectMany(any());
    }

    @Test
    void 查询详情返回Mapper第一条结果() {
        when(mapper.selectMany(any())).thenReturn(List.of(news(9L, "详情")));

        News result = service.queryNewsInfo(9L);

        assertNotNull(result);
        assertEquals(9L, result.getId());
        verify(mapper).selectMany(any());
    }

    @Test
    void 查询详情结果为空时抛出越界异常记录当前行为() {
        when(mapper.selectMany(any())).thenReturn(List.of());
        assertThrows(IndexOutOfBoundsException.class, () -> service.queryNewsInfo(404L));
    }

    @Test
    void 新闻分页返回Mapper数据并封装VO() {
        when(mapper.selectMany(any())).thenReturn(List.of(news(1L, "分页新闻")));

        PageBean<News> page = service.listByPage(1, 10);

        assertNotNull(page);
        assertNotNull(page.getList());
        assertEquals(1, page.getList().size());
        verify(mapper).selectMany(any());
    }

    @Test
    void 增加阅读量委托Mapper() {
        service.addReadCount(55);
        verify(mapper).addReadCount(55);
    }
}
