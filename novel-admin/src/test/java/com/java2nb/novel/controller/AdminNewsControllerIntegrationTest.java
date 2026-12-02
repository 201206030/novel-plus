package com.java2nb.novel.controller;

import com.java2nb.novel.entity.News;
import com.java2nb.novel.entity.NewsCategory;
import com.java2nb.novel.service.NewsService;
import io.github.xxyopen.model.page.PageBean;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.converter.json.MappingJackson2HttpMessageConverter;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/**
 * NewsController（后台）集成测试：新闻与新闻分类的增删改查、默认分页与下拉数据。
 */
class AdminNewsControllerIntegrationTest {

    private NewsService newsService;
    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        newsService = mock(NewsService.class);
        mockMvc = MockMvcBuilders.standaloneSetup(new NewsController(newsService))
            .setMessageConverters(new MappingJackson2HttpMessageConverter())
            .build();
    }

    @Test
    void 新闻列表使用默认分页() throws Exception {
        when(newsService.newsList(null, 1, 10)).thenReturn(new PageBean<>(1, 10, 0, List.of()));

        mockMvc.perform(get("/news/news/list"))
            .andExpect(jsonPath("$.code").value(200));

        verify(newsService).newsList(null, 1, 10);
    }

    @Test
    void 新闻列表传递关键字() throws Exception {
        when(newsService.newsList("公告", 1, 10)).thenReturn(new PageBean<>(1, 10, 0, List.of()));

        mockMvc.perform(get("/news/news/list").param("keyword", "公告"))
            .andExpect(jsonPath("$.code").value(200));

        verify(newsService).newsList("公告", 1, 10);
    }

    @Test
    void 新闻详情按ID查询() throws Exception {
        News news = new News();
        news.setId(9L);
        news.setTitle("站点公告");
        when(newsService.newsGet(9L)).thenReturn(news);

        mockMvc.perform(get("/news/news/get").param("id", "9"))
            .andExpect(jsonPath("$.data.title").value("站点公告"));
    }

    @Test
    void 保存新闻绑定表单并委托() throws Exception {
        mockMvc.perform(post("/news/news/save").param("title", "公告").param("content", "正文"))
            .andExpect(jsonPath("$.code").value(200));

        verify(newsService).newsSave(argThat(n -> "公告".equals(n.getTitle())));
    }

    @Test
    void 更新新闻委托() throws Exception {
        mockMvc.perform(post("/news/news/update").param("id", "9").param("title", "新公告"))
            .andExpect(jsonPath("$.code").value(200));

        verify(newsService).newsUpdate(any(News.class));
    }

    @Test
    void 删除与批量删除新闻() throws Exception {
        mockMvc.perform(post("/news/news/remove").param("id", "9")).andExpect(jsonPath("$.code").value(200));
        mockMvc.perform(post("/news/news/batchRemove").param("ids", "1,2")).andExpect(jsonPath("$.code").value(200));

        verify(newsService).newsRemove(9L);
        verify(newsService).newsBatchRemove("1,2");
    }

    @Test
    void 分类列表与详情() throws Exception {
        NewsCategory category = new NewsCategory();
        category.setId(3);
        category.setName("公告");
        when(newsService.categoryGet(3)).thenReturn(category);
        when(newsService.categoryList(null, 1, 10)).thenReturn(new PageBean<>(1, 10, 0, List.of()));

        mockMvc.perform(get("/news/category/list")).andExpect(jsonPath("$.code").value(200));
        mockMvc.perform(get("/news/category/get").param("id", "3"))
            .andExpect(jsonPath("$.data.name").value("公告"));
    }

    @Test
    void 分类下拉固定查询前100条() throws Exception {
        when(newsService.categoryList(null, 1, 100)).thenReturn(new PageBean<>(1, 100, 0, List.of()));

        mockMvc.perform(get("/news/category/all")).andExpect(jsonPath("$.code").value(200));

        verify(newsService).categoryList(null, 1, 100);
    }

    @Test
    void 分类增删改委托() throws Exception {
        mockMvc.perform(post("/news/category/save").param("name", "公告")).andExpect(jsonPath("$.code").value(200));
        mockMvc.perform(post("/news/category/update").param("id", "3").param("name", "新公告"))
            .andExpect(jsonPath("$.code").value(200));
        mockMvc.perform(post("/news/category/remove").param("id", "3")).andExpect(jsonPath("$.code").value(200));
        mockMvc.perform(post("/news/category/batchRemove").param("ids", "1,2"))
            .andExpect(jsonPath("$.code").value(200));

        verify(newsService).categorySave(any(NewsCategory.class));
        verify(newsService).categoryUpdate(any(NewsCategory.class));
        verify(newsService).categoryRemove(3);
        verify(newsService).categoryBatchRemove("1,2");
    }
}
