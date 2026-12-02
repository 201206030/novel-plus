package com.java2nb.novel.controller;

import com.java2nb.novel.entity.UserBookList;
import com.java2nb.novel.service.BookListService;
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
 * BookListController 集成测试：书单及书单条目的筛选、增删改与用户下拉。
 */
class BookListControllerIntegrationTest {

    private BookListService bookListService;
    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        bookListService = mock(BookListService.class);
        mockMvc = MockMvcBuilders.standaloneSetup(new BookListController(bookListService))
            .setMessageConverters(new MappingJackson2HttpMessageConverter())
            .build();
    }

    @Test
    void 书单列表使用默认分页() throws Exception {
        when(bookListService.list(null, null, 1, 10)).thenReturn(new PageBean<>(1, 10, 0, List.of()));

        mockMvc.perform(get("/bookList/bookList/list"))
            .andExpect(jsonPath("$.code").value(200));

        verify(bookListService).list(null, null, 1, 10);
    }

    @Test
    void 书单列表传递关键字与用户筛选() throws Exception {
        when(bookListService.list("我的", 5L, 1, 10)).thenReturn(new PageBean<>(1, 10, 0, List.of()));

        mockMvc.perform(get("/bookList/bookList/list").param("keyword", "我的").param("userId", "5"))
            .andExpect(jsonPath("$.code").value(200));

        verify(bookListService).list("我的", 5L, 1, 10);
    }

    @Test
    void 书单详情按ID查询() throws Exception {
        mockMvc.perform(get("/bookList/bookList/get").param("id", "9"))
            .andExpect(jsonPath("$.code").value(200));

        verify(bookListService).get(9L);
    }

    @Test
    void 用户下拉传递关键字() throws Exception {
        when(bookListService.userOptions("张")).thenReturn(List.of());

        mockMvc.perform(get("/bookList/bookList/users").param("keyword", "张"))
            .andExpect(jsonPath("$.code").value(200));

        verify(bookListService).userOptions("张");
    }

    @Test
    void 书单增删改委托() throws Exception {
        mockMvc.perform(post("/bookList/bookList/save").param("name", "我的书单")).andExpect(jsonPath("$.code").value(200));
        mockMvc.perform(post("/bookList/bookList/update").param("id", "9").param("name", "新书单"))
            .andExpect(jsonPath("$.code").value(200));
        mockMvc.perform(post("/bookList/bookList/remove").param("id", "9")).andExpect(jsonPath("$.code").value(200));
        mockMvc.perform(post("/bookList/bookList/batchRemove").param("ids", "1,2"))
            .andExpect(jsonPath("$.code").value(200));

        verify(bookListService).save(any(UserBookList.class));
        verify(bookListService).update(any(UserBookList.class));
        verify(bookListService).remove(9L);
        verify(bookListService).batchRemove("1,2");
    }

    @Test
    void 书单条目列表按书单分页() throws Exception {
        when(bookListService.itemList(9L, 1, 10)).thenReturn(new PageBean<>(1, 10, 0, List.of()));

        mockMvc.perform(get("/bookList/item/list").param("listId", "9"))
            .andExpect(jsonPath("$.code").value(200));

        verify(bookListService).itemList(9L, 1, 10);
    }

    @Test
    void 添加书单条目传递备注() throws Exception {
        mockMvc.perform(post("/bookList/item/save").param("listId", "9").param("bookId", "3").param("remark", "推荐"))
            .andExpect(jsonPath("$.code").value(200));

        verify(bookListService).itemAdd(9L, 3L, "推荐");
    }

    @Test
    void 添加书单条目备注可省略() throws Exception {
        mockMvc.perform(post("/bookList/item/save").param("listId", "9").param("bookId", "3"))
            .andExpect(jsonPath("$.code").value(200));

        verify(bookListService).itemAdd(9L, 3L, null);
    }

    @Test
    void 修改与删除书单条目() throws Exception {
        mockMvc.perform(post("/bookList/item/update").param("id", "1").param("remark", "新备注"))
            .andExpect(jsonPath("$.code").value(200));
        mockMvc.perform(post("/bookList/item/remove").param("id", "1")).andExpect(jsonPath("$.code").value(200));

        verify(bookListService).itemUpdate(1L, "新备注");
        verify(bookListService).itemRemove(1L);
    }
}
