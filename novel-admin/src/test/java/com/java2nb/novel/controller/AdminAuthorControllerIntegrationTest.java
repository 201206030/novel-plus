package com.java2nb.novel.controller;

import com.java2nb.novel.entity.Author;
import com.java2nb.novel.entity.AuthorCode;
import com.java2nb.novel.service.AuthorIncomeService;
import com.java2nb.novel.service.AuthorService;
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
 * AuthorController（后台）集成测试：作家与邀请码管理、作家收入结算。
 */
class AdminAuthorControllerIntegrationTest {

    private AuthorService authorService;
    private AuthorIncomeService authorIncomeService;
    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        authorService = mock(AuthorService.class);
        authorIncomeService = mock(AuthorIncomeService.class);
        mockMvc = MockMvcBuilders.standaloneSetup(new AuthorController(authorService, authorIncomeService))
            .setMessageConverters(new MappingJackson2HttpMessageConverter())
            .build();
    }

    @Test
    void 作家列表使用默认分页() throws Exception {
        when(authorService.authorList(null, 1, 10)).thenReturn(new PageBean<>(1, 10, 0, List.of()));

        mockMvc.perform(get("/author/author/list"))
            .andExpect(jsonPath("$.code").value(200));

        verify(authorService).authorList(null, 1, 10);
    }

    @Test
    void 作家详情与增删改委托() throws Exception {
        mockMvc.perform(get("/author/author/get").param("id", "3")).andExpect(jsonPath("$.code").value(200));
        mockMvc.perform(post("/author/author/save").param("penName", "笔名")).andExpect(jsonPath("$.code").value(200));
        mockMvc.perform(post("/author/author/update").param("id", "3").param("penName", "新笔名"))
            .andExpect(jsonPath("$.code").value(200));
        mockMvc.perform(post("/author/author/remove").param("id", "3")).andExpect(jsonPath("$.code").value(200));
        mockMvc.perform(post("/author/author/batchRemove").param("ids", "1,2"))
            .andExpect(jsonPath("$.code").value(200));

        verify(authorService).authorGet(3L);
        verify(authorService).authorSave(any(Author.class));
        verify(authorService).authorUpdate(any(Author.class));
        verify(authorService).authorRemove(3L);
        verify(authorService).authorBatchRemove("1,2");
    }

    @Test
    void 修改作家状态() throws Exception {
        mockMvc.perform(post("/author/author/status").param("id", "3").param("status", "1"))
            .andExpect(jsonPath("$.code").value(200));

        verify(authorService).authorStatus(3L, (byte) 1);
    }

    @Test
    void 邀请码列表与详情() throws Exception {
        when(authorService.codeList(null, 1, 10)).thenReturn(new PageBean<>(1, 10, 0, List.of()));

        mockMvc.perform(get("/author/authorCode/list")).andExpect(jsonPath("$.code").value(200));
        mockMvc.perform(get("/author/authorCode/get").param("id", "1")).andExpect(jsonPath("$.code").value(200));

        verify(authorService).codeList(null, 1, 10);
        verify(authorService).codeGet(1L);
    }

    @Test
    void 邀请码增删改委托() throws Exception {
        mockMvc.perform(post("/author/authorCode/save").param("inviteCode", "ABC")).andExpect(jsonPath("$.code").value(200));
        mockMvc.perform(post("/author/authorCode/update").param("id", "1").param("inviteCode", "XYZ"))
            .andExpect(jsonPath("$.code").value(200));
        mockMvc.perform(post("/author/authorCode/remove").param("id", "1")).andExpect(jsonPath("$.code").value(200));
        mockMvc.perform(post("/author/authorCode/batchRemove").param("ids", "1,2"))
            .andExpect(jsonPath("$.code").value(200));

        verify(authorService).codeSave(any(AuthorCode.class));
        verify(authorService).codeUpdate(any(AuthorCode.class));
        verify(authorService).codeRemove(1L);
        verify(authorService).codeBatchRemove("1,2");
    }

    @Test
    void 收入列表按支付状态与月份筛选() throws Exception {
        when(authorIncomeService.incomeList(null, (byte) 1, "2026-11", 1, 10))
            .thenReturn(new PageBean<>(1, 10, 0, List.of()));

        mockMvc.perform(get("/author/income/list").param("payStatus", "1").param("month", "2026-11"))
            .andExpect(jsonPath("$.code").value(200));

        verify(authorIncomeService).incomeList(null, (byte) 1, "2026-11", 1, 10);
    }

    @Test
    void 单条结算返回成功() throws Exception {
        mockMvc.perform(post("/author/income/settle").param("id", "1"))
            .andExpect(jsonPath("$.code").value(200));

        verify(authorIncomeService).incomeSettle(1L);
    }

    @Test
    void 批量结算返回结算条数() throws Exception {
        when(authorIncomeService.incomeBatchSettle("1,2")).thenReturn(2);

        mockMvc.perform(post("/author/income/batchSettle").param("ids", "1,2"))
            .andExpect(jsonPath("$.data").value(2));

        verify(authorIncomeService).incomeBatchSettle("1,2");
    }

    @Test
    void 全部结算返回结算条数() throws Exception {
        when(authorIncomeService.incomeSettleAll()).thenReturn(5);

        mockMvc.perform(post("/author/income/settleAll"))
            .andExpect(jsonPath("$.data").value(5));

        verify(authorIncomeService).incomeSettleAll();
    }
}
