package com.java2nb.novel.service;

import com.java2nb.novel.core.cache.CacheKey;
import com.java2nb.novel.core.cache.CacheService;
import com.java2nb.novel.entity.News;
import com.java2nb.novel.entity.NewsCategory;
import com.java2nb.novel.mapper.NewsCategoryMapper;
import com.java2nb.novel.mapper.NewsMapper;
import io.github.xxyopen.web.exception.BusinessException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

/**
 * NewsService 单元测试：新闻/类别 CRUD、分类名回填与首页新闻缓存失效。
 */
class NewsServiceTest {

    private NewsMapper newsMapper;
    private NewsCategoryMapper categoryMapper;
    private CacheService cacheService;
    private NewsService service;

    @BeforeEach
    void setUp() {
        newsMapper = mock(NewsMapper.class);
        categoryMapper = mock(NewsCategoryMapper.class);
        cacheService = mock(CacheService.class);
        service = new NewsService(newsMapper, categoryMapper, cacheService);
    }

    @Test
    void 新闻列表应包装查询结果() {
        when(newsMapper.select(any())).thenReturn(List.of(new News()));
        assertNotNull(service.newsList("关键词", 1, 10));
        verify(newsMapper).select(any());
    }

    @Test
    void 新闻详情不存在应抛业务异常() {
        when(newsMapper.selectByPrimaryKey(1L)).thenReturn(Optional.empty());
        assertEquals("新闻不存在", assertThrows(BusinessException.class,
                () -> service.newsGet(1L)).getResultCode().getMsg());
    }

    @Test
    void 新增新闻应回填分类名补默认阅读数并失效缓存() {
        NewsCategory category = new NewsCategory();
        category.setName("公告");
        when(categoryMapper.selectByPrimaryKey(3)).thenReturn(Optional.of(category));
        News news = new News();
        news.setCatId(3);

        service.newsSave(news);

        assertEquals("公告", news.getCatName());
        assertEquals(0L, news.getReadCount());
        assertNotNull(news.getCreateTime());
        assertNotNull(news.getUpdateTime());
        verify(newsMapper).insertSelective(news);
        verify(cacheService).del(CacheKey.INDEX_NEWS_KEY);
    }

    @Test
    void 新增新闻保留传入阅读数且无分类时不查类别表() {
        News news = new News();
        news.setReadCount(99L);
        service.newsSave(news);
        assertEquals(99L, news.getReadCount());
        verifyNoInteractions(categoryMapper);
    }

    @Test
    void 修改与删除新闻均应失效缓存() {
        News news = new News();
        service.newsUpdate(news);
        assertNotNull(news.getUpdateTime());
        verify(newsMapper).updateByPrimaryKeySelective(news);
        verify(cacheService).del(CacheKey.INDEX_NEWS_KEY);

        service.newsRemove(5L);
        verify(newsMapper).deleteByPrimaryKey(5L);
        verify(cacheService, times(2)).del(CacheKey.INDEX_NEWS_KEY);
    }

    @Test
    void 批量删除空ID不应触发删除与缓存失效() {
        service.newsBatchRemove(null);
        verify(newsMapper, never()).delete(any(org.mybatis.dynamic.sql.delete.DeleteDSLCompleter.class));
        verifyNoInteractions(cacheService);
    }

    @Test
    void 类别CRUD应委托Mapper() {
        when(categoryMapper.select(any())).thenReturn(List.of(new NewsCategory()));
        assertNotNull(service.categoryList(null, 1, 10));

        NewsCategory category = new NewsCategory();
        category.setId(2);
        when(categoryMapper.selectByPrimaryKey(2)).thenReturn(Optional.of(category));
        assertSame(category, service.categoryGet(2));

        NewsCategory newCategory = new NewsCategory();
        service.categorySave(newCategory);
        assertNotNull(newCategory.getCreateTime());
        assertNotNull(newCategory.getUpdateTime());
        verify(categoryMapper).insertSelective(newCategory);

        service.categoryUpdate(newCategory);
        assertNotNull(newCategory.getUpdateTime());
        verify(categoryMapper).updateByPrimaryKeySelective(newCategory);

        service.categoryRemove(2);
        verify(categoryMapper).deleteByPrimaryKey(2);
    }

    @Test
    void 类别详情不存在应抛业务异常() {
        when(categoryMapper.selectByPrimaryKey(9)).thenReturn(Optional.empty());
        assertEquals("类别不存在", assertThrows(BusinessException.class,
                () -> service.categoryGet(9)).getResultCode().getMsg());
    }
}
