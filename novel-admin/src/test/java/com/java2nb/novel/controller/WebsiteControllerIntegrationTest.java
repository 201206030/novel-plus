package com.java2nb.novel.controller;

import com.java2nb.novel.entity.BookSetting;
import com.java2nb.novel.entity.FriendLink;
import com.java2nb.novel.entity.WebsiteInfo;
import com.java2nb.novel.service.WebsiteService;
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
 * WebsiteController 集成测试：站点信息、友情链接与首页轮播设置的增删改查。
 */
class WebsiteControllerIntegrationTest {

    private WebsiteService websiteService;
    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        websiteService = mock(WebsiteService.class);
        mockMvc = MockMvcBuilders.standaloneSetup(new WebsiteController(websiteService))
            .setMessageConverters(new MappingJackson2HttpMessageConverter())
            .build();
    }

    @Test
    void 查询站点信息() throws Exception {
        WebsiteInfo info = new WebsiteInfo();
        info.setName("小说精品屋");
        when(websiteService.getWebsiteInfo()).thenReturn(info);

        mockMvc.perform(get("/website/websiteInfo/get"))
            .andExpect(jsonPath("$.code").value(200))
            .andExpect(jsonPath("$.data.name").value("小说精品屋"));
    }

    @Test
    void 更新站点信息绑定表单() throws Exception {
        mockMvc.perform(post("/website/websiteInfo/update").param("name", "新站点"))
            .andExpect(jsonPath("$.code").value(200));

        verify(websiteService).updateWebsiteInfo(any(WebsiteInfo.class));
    }

    @Test
    void 友情链接列表默认分页() throws Exception {
        when(websiteService.friendLinkList(null, 1, 10)).thenReturn(new PageBean<>(1, 10, 0, List.of()));

        mockMvc.perform(get("/website/friendLink/list"))
            .andExpect(jsonPath("$.code").value(200));

        verify(websiteService).friendLinkList(null, 1, 10);
    }

    @Test
    void 友情链接详情按ID查询() throws Exception {
        mockMvc.perform(get("/website/friendLink/get").param("id", "3"))
            .andExpect(jsonPath("$.code").value(200));

        verify(websiteService).friendLinkGet(3);
    }

    @Test
    void 友情链接增删改委托() throws Exception {
        mockMvc.perform(post("/website/friendLink/save").param("name", "友链")).andExpect(jsonPath("$.code").value(200));
        mockMvc.perform(post("/website/friendLink/update").param("id", "3").param("name", "新友链"))
            .andExpect(jsonPath("$.code").value(200));
        mockMvc.perform(post("/website/friendLink/remove").param("id", "3")).andExpect(jsonPath("$.code").value(200));
        mockMvc.perform(post("/website/friendLink/batchRemove").param("ids", "1,2"))
            .andExpect(jsonPath("$.code").value(200));

        verify(websiteService).friendLinkSave(any(FriendLink.class));
        verify(websiteService).friendLinkUpdate(any(FriendLink.class));
        verify(websiteService).friendLinkRemove(3);
        verify(websiteService).friendLinkBatchRemove("1,2");
    }

    @Test
    void 首页设置列表默认分页() throws Exception {
        when(websiteService.settingList(null, 1, 10)).thenReturn(new PageBean<>(1, 10, 0, List.of()));

        mockMvc.perform(get("/website/bookSetting/list"))
            .andExpect(jsonPath("$.code").value(200));

        verify(websiteService).settingList(null, 1, 10);
    }

    @Test
    void 首页设置按类型筛选() throws Exception {
        when(websiteService.settingList((byte) 1, 1, 10)).thenReturn(new PageBean<>(1, 10, 0, List.of()));

        mockMvc.perform(get("/website/bookSetting/list").param("type", "1"))
            .andExpect(jsonPath("$.code").value(200));

        verify(websiteService).settingList((byte) 1, 1, 10);
    }

    @Test
    void 首页设置增删改委托() throws Exception {
        mockMvc.perform(post("/website/bookSetting/save").param("bookId", "9")).andExpect(jsonPath("$.code").value(200));
        mockMvc.perform(post("/website/bookSetting/update").param("id", "1").param("bookId", "9"))
            .andExpect(jsonPath("$.code").value(200));
        mockMvc.perform(post("/website/bookSetting/remove").param("id", "1")).andExpect(jsonPath("$.code").value(200));
        mockMvc.perform(post("/website/bookSetting/batchRemove").param("ids", "1,2"))
            .andExpect(jsonPath("$.code").value(200));

        verify(websiteService).settingSave(any(BookSetting.class));
        verify(websiteService).settingUpdate(any(BookSetting.class));
        verify(websiteService).settingRemove(1L);
        verify(websiteService).settingBatchRemove("1,2");
    }
}
