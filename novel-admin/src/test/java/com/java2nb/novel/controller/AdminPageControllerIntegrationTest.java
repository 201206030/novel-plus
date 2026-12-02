package com.java2nb.novel.controller;

import com.java2nb.novel.service.AdminAuthService;
import com.java2nb.novel.service.WebsiteService;
import com.java2nb.novel.vo.SysMenuVO;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/**
 * 后台页面 PageController 集成测试：页面路由到视图名、侧边菜单与页头站点信息装配。
 */
class AdminPageControllerIntegrationTest {

    private AdminAuthService adminAuthService;
    private WebsiteService websiteService;
    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        adminAuthService = mock(AdminAuthService.class);
        websiteService = mock(WebsiteService.class);
        mockMvc = MockMvcBuilders.standaloneSetup(new com.java2nb.novel.controller.page.PageController(
                adminAuthService, websiteService))
            .build();
    }

    private String viewName(MvcResult result) {
        return result.getModelAndView() == null ? null : result.getModelAndView().getViewName();
    }

    @Test
    void 一级页面直接返回同名视图() throws Exception {
        MvcResult r = mockMvc.perform(get("/login.html")).andExpect(status().isOk()).andReturn();
        assertEquals("login", viewName(r));
    }

    @Test
    void 二级页面拼接模块与视图名() throws Exception {
        MvcResult r = mockMvc.perform(get("/book/list.html")).andExpect(status().isOk()).andReturn();
        assertEquals("book/list", viewName(r));
    }

    @Test
    void 首页返回index视图() throws Exception {
        MvcResult r = mockMvc.perform(get("/index.html")).andExpect(status().isOk()).andReturn();
        assertEquals("admin/index", viewName(r));
    }

    @Test
    void 侧边菜单来自当前登录用户() throws Exception {
        SysMenuVO menu = new SysMenuVO();
        menu.setName("作品管理");
        when(adminAuthService.currentSideMenus()).thenReturn(List.of(menu));

        MvcResult r = mockMvc.perform(get("/login.html")).andReturn();

        assertEquals(1, ((List<?>) r.getModelAndView().getModel().get("sideMenus")).size());
    }

    @Test
    void 页头站点信息取自站点配置() throws Exception {
        com.java2nb.novel.entity.WebsiteInfo info = new com.java2nb.novel.entity.WebsiteInfo();
        info.setName("小说精品屋");
        info.setDomain("example.com");
        when(websiteService.getWebsiteInfo()).thenReturn(info);

        MvcResult r = mockMvc.perform(get("/login.html")).andReturn();

        @SuppressWarnings("unchecked")
        Map<String, String> site = (Map<String, String>) r.getModelAndView().getModel().get("headerSite");
        assertEquals("小说精品屋后台管理", site.get("name"));
        assertEquals("http://example.com", site.get("url"));
    }

    @Test
    void 站点信息查询异常时使用默认页头() throws Exception {
        when(websiteService.getWebsiteInfo()).thenThrow(new RuntimeException("db down"));

        MvcResult r = mockMvc.perform(get("/login.html")).andReturn();

        @SuppressWarnings("unchecked")
        Map<String, String> site = (Map<String, String>) r.getModelAndView().getModel().get("headerSite");
        assertEquals("小说精品屋后台管理", site.get("name"));
        assertNull(site.get("url"));
    }

    @Test
    void 协议相对域名补全http前缀() throws Exception {
        com.java2nb.novel.entity.WebsiteInfo info = new com.java2nb.novel.entity.WebsiteInfo();
        info.setDomain("//cdn.example.com");
        when(websiteService.getWebsiteInfo()).thenReturn(info);

        MvcResult r = mockMvc.perform(get("/login.html")).andReturn();

        @SuppressWarnings("unchecked")
        Map<String, String> site = (Map<String, String>) r.getModelAndView().getModel().get("headerSite");
        assertEquals("http://cdn.example.com", site.get("url"));
    }

    @Test
    void 未配置域名时页头无链接() throws Exception {
        when(websiteService.getWebsiteInfo()).thenReturn(new com.java2nb.novel.entity.WebsiteInfo());

        MvcResult r = mockMvc.perform(get("/login.html")).andReturn();

        @SuppressWarnings("unchecked")
        Map<String, String> site = (Map<String, String>) r.getModelAndView().getModel().get("headerSite");
        assertNull(site.get("url"));
    }
}
