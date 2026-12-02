package com.java2nb.novel.controller.page;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * 采集端 PageController 集成测试：模板路由到视图名的映射规则。
 */
class CrawlPageControllerIntegrationTest {

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.standaloneSetup(new PageController()).build();
    }

    private String viewName(MvcResult result) {
        return result.getModelAndView() == null ? null : result.getModelAndView().getViewName();
    }

    @Test
    void 一级页面返回同名视图() throws Exception {
        MvcResult r = mockMvc.perform(get("/login.html")).andExpect(status().isOk()).andReturn();
        assertEquals("login", viewName(r));
    }

    @Test
    void 二级页面拼接模块与视图() throws Exception {
        MvcResult r = mockMvc.perform(get("/source/list.html")).andExpect(status().isOk()).andReturn();
        assertEquals("source/list", viewName(r));
    }

    @Test
    void 三级页面拼接模块分类与视图() throws Exception {
        MvcResult r = mockMvc.perform(get("/source/1/detail.html")).andExpect(status().isOk()).andReturn();
        assertEquals("source/1/detail", viewName(r));
    }

    @Test
    void 根路径与首页映射到采集端首页() throws Exception {
        assertEquals("crawl/index", viewName(mockMvc.perform(get("/")).andReturn()));
        assertEquals("crawl/index", viewName(mockMvc.perform(get("/index.html")).andReturn()));
    }
}
