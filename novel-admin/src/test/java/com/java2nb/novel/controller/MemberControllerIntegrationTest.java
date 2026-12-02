package com.java2nb.novel.controller;

import com.java2nb.novel.entity.User;
import com.java2nb.novel.service.MemberService;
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
 * MemberController 集成测试：会员管理、余额调整、购买记录与用户反馈。
 */
class MemberControllerIntegrationTest {

    private MemberService memberService;
    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        memberService = mock(MemberService.class);
        mockMvc = MockMvcBuilders.standaloneSetup(new MemberController(memberService))
            .setMessageConverters(new MappingJackson2HttpMessageConverter())
            .build();
    }

    @Test
    void 会员列表使用默认分页() throws Exception {
        when(memberService.userList(null, 1, 10)).thenReturn(new PageBean<>(1, 10, 0, List.of()));

        mockMvc.perform(get("/member/user/list"))
            .andExpect(jsonPath("$.code").value(200));

        verify(memberService).userList(null, 1, 10);
    }

    @Test
    void 会员列表按关键字搜索() throws Exception {
        when(memberService.userList("138", 1, 10)).thenReturn(new PageBean<>(1, 10, 0, List.of()));

        mockMvc.perform(get("/member/user/list").param("keyword", "138"))
            .andExpect(jsonPath("$.code").value(200));

        verify(memberService).userList("138", 1, 10);
    }

    @Test
    void 会员详情与新增修改删除() throws Exception {
        mockMvc.perform(get("/member/user/get").param("id", "5")).andExpect(jsonPath("$.code").value(200));
        mockMvc.perform(post("/member/user/save").param("username", "13812345678")).andExpect(jsonPath("$.code").value(200));
        mockMvc.perform(post("/member/user/update").param("id", "5").param("nickName", "书虫"))
            .andExpect(jsonPath("$.code").value(200));
        mockMvc.perform(post("/member/user/remove").param("id", "5")).andExpect(jsonPath("$.code").value(200));
        mockMvc.perform(post("/member/user/batchRemove").param("ids", "1,2")).andExpect(jsonPath("$.code").value(200));

        verify(memberService).userGet(5L);
        verify(memberService).userSave(any(User.class));
        verify(memberService).userUpdate(any(User.class));
        verify(memberService).userRemove(5L);
        verify(memberService).userBatchRemove("1,2");
    }

    @Test
    void 封禁与解封会员() throws Exception {
        mockMvc.perform(post("/member/user/ban").param("id", "5").param("status", "1"))
            .andExpect(jsonPath("$.code").value(200));

        verify(memberService).userBan(5L, (byte) 1);
    }

    @Test
    void 调整余额返回最新余额() throws Exception {
        when(memberService.userAdjustBalance(5L, 100L)).thenReturn(200L);

        mockMvc.perform(post("/member/user/adjustBalance").param("id", "5").param("amount", "100"))
            .andExpect(jsonPath("$.code").value(200))
            .andExpect(jsonPath("$.data").value(200));

        verify(memberService).userAdjustBalance(5L, 100L);
    }

    @Test
    void 购买记录按关键字与用户筛选() throws Exception {
        when(memberService.buyRecordList(null, 5L, 1, 10)).thenReturn(new PageBean<>(1, 10, 0, List.of()));

        mockMvc.perform(get("/member/buyRecord/list").param("userId", "5"))
            .andExpect(jsonPath("$.code").value(200));

        verify(memberService).buyRecordList(null, 5L, 1, 10);
    }

    @Test
    void 用户反馈列表与详情() throws Exception {
        when(memberService.feedbackList(null, 1, 10)).thenReturn(new PageBean<>(1, 10, 0, List.of()));

        mockMvc.perform(get("/member/userFeedback/list")).andExpect(jsonPath("$.code").value(200));
        mockMvc.perform(get("/member/userFeedback/get").param("id", "3")).andExpect(jsonPath("$.code").value(200));

        verify(memberService).feedbackList(null, 1, 10);
        verify(memberService).feedbackGet(3L);
    }

    @Test
    void 用户反馈增删改委托() throws Exception {
        mockMvc.perform(post("/member/userFeedback/save").param("content", "反馈")).andExpect(jsonPath("$.code").value(200));
        mockMvc.perform(post("/member/userFeedback/update").param("id", "3").param("content", "已处理"))
            .andExpect(jsonPath("$.code").value(200));
        mockMvc.perform(post("/member/userFeedback/remove").param("id", "3")).andExpect(jsonPath("$.code").value(200));
        mockMvc.perform(post("/member/userFeedback/batchRemove").param("ids", "3,4"))
            .andExpect(jsonPath("$.code").value(200));

        verify(memberService).feedbackSave(any());
        verify(memberService).feedbackUpdate(any());
        verify(memberService).feedbackRemove(3L);
        verify(memberService).feedbackBatchRemove("3,4");
    }
}
