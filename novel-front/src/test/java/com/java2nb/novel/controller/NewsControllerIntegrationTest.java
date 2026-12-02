package com.java2nb.novel.controller;

import com.java2nb.novel.core.enums.ResponseStatus;
import com.java2nb.novel.entity.News;
import com.java2nb.novel.service.NewsService;
import io.github.xxyopen.model.page.PageBean;
import io.github.xxyopen.model.resp.RestResult;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.converter.json.MappingJackson2HttpMessageConverter;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/**
 * NewsController 集成测试：MockMvc 验证参数绑定、默认值、路径变量、业务错误码与 Service 调用。
 */
class NewsControllerIntegrationTest {

    private NewsService service;
    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        service = mock(NewsService.class);
        mockMvc = MockMvcBuilders.standaloneSetup(new NewsController(service))
            .setMessageConverters(new MappingJackson2HttpMessageConverter())
            .build();
    }

    private News news(Long id, String title) {
        News n = new News();
        n.setId(id);
        n.setTitle(title);
        return n;
    }

    @Test
    void listIndexNews_shouldWrapServiceResult() throws Exception {
        when(service.listIndexNews()).thenReturn(List.of(news(1L, "公告")));
        mockMvc.perform(get("/news/listIndexNews"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.code").value(200))
            .andExpect(jsonPath("$.data[0].id").value(1))
            .andExpect(jsonPath("$.data[0].title").value("公告"));
        verify(service).listIndexNews();
    }

    @Test
    void listByPage_shouldUseDefaultParams() throws Exception {
        when(service.listByPage(1, 5)).thenReturn(new PageBean<>(1, 5, 0, List.of()));
        mockMvc.perform(get("/news/listByPage"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.code").value(200));
        verify(service).listByPage(1, 5);
    }

    @Test
    void listByPage_shouldBindExplicitParams() throws Exception {
        when(service.listByPage(3, 20)).thenReturn(new PageBean<>(3, 20, 0, List.of()));
        mockMvc.perform(get("/news/listByPage").param("curr", "3").param("limit", "20"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.code").value(200));
        verify(service).listByPage(3, 20);
    }

    @Test
    void detail_shouldReturnNewsForValidId() throws Exception {
        when(service.queryNewsInfo(7L)).thenReturn(news(7L, "详情"));
        mockMvc.perform(get("/news/detail/7"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.code").value(200))
            .andExpect(jsonPath("$.data.title").value("详情"));
        verify(service).queryNewsInfo(7L);
    }

    @Test
    void detail_shouldReturnBusinessErrorWhenServiceThrows() throws Exception {
        when(service.queryNewsInfo(99L)).thenThrow(new RuntimeException("not found"));
        mockMvc.perform(get("/news/detail/99"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.code").value(ResponseStatus.NEWS_NOT_EXISTS.getCode()))
            .andExpect(jsonPath("$.msg").value(ResponseStatus.NEWS_NOT_EXISTS.getMsg()));
    }

    @Test
    void detail_shouldReturnBusinessErrorWhenServiceReturnsNull() throws Exception {
        when(service.queryNewsInfo(100L)).thenReturn(null);
        mockMvc.perform(get("/news/detail/100"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.code").value(ResponseStatus.NEWS_NOT_EXISTS.getCode()));
    }

    @Test
    void detail_shouldReturn400ForNonNumericId() throws Exception {
        mockMvc.perform(get("/news/detail/abc"))
            .andExpect(status().isBadRequest());
        verifyNoInteractions(service);
    }

    @Test
    void addReadCount_shouldBindRequestParamAndReturnOk() throws Exception {
        mockMvc.perform(post("/news/addReadCount").param("newsId", "42"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.code").value(200));
        verify(service).addReadCount(42);
    }

    @Test
    void addReadCount_shouldReturn400WhenMissingParam() throws Exception {
        mockMvc.perform(post("/news/addReadCount"))
            .andExpect(status().isBadRequest());
        verifyNoInteractions(service);
    }
}
