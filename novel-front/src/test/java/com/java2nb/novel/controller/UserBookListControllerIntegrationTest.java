package com.java2nb.novel.controller;

import com.java2nb.novel.core.bean.UserDetails;
import com.java2nb.novel.core.utils.JwtTokenUtil;
import com.java2nb.novel.service.UserBookListService;
import com.java2nb.novel.vo.BookListVO;
import io.github.xxyopen.model.page.PageBean;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.converter.json.MappingJackson2HttpMessageConverter;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.util.List;

import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/**
 * UserBookListController 集成测试：书单广场/我的/详情与增删改端点。
 */
class UserBookListControllerIntegrationTest {

    private static final String TOKEN = "test-token";
    private static final Long USER_ID = 1001L;

    private UserBookListService service;
    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        service = mock(UserBookListService.class);
        JwtTokenUtil jwtTokenUtil = mock(JwtTokenUtil.class);
        UserDetails user = new UserDetails();
        user.setId(USER_ID);
        when(jwtTokenUtil.getUserDetailsFromToken(TOKEN)).thenReturn(user);

        UserBookListController controller = new UserBookListController(service);
        controller.setJwtTokenUtil(jwtTokenUtil);
        mockMvc = MockMvcBuilders.standaloneSetup(controller)
            .setMessageConverters(new MappingJackson2HttpMessageConverter())
            .build();
    }

    @Test
    void 书单广场_默认分页参数() throws Exception {
        when(service.listPlazaPage(1, 10)).thenReturn(new PageBean<>(1, 10, 0, List.of()));
        mockMvc.perform(get("/bookList/plaza"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.code").value(200));
        verify(service).listPlazaPage(1, 10);
    }

    @Test
    void 书单广场_显式分页参数() throws Exception {
        when(service.listPlazaPage(2, 5)).thenReturn(new PageBean<>(2, 5, 0, List.of()));
        mockMvc.perform(get("/bookList/plaza").param("curr", "2").param("limit", "5"))
            .andExpect(status().isOk());
        verify(service).listPlazaPage(2, 5);
    }

    @Test
    void 我的书单_未登录返回错误码且已登录返回分页() throws Exception {
        mockMvc.perform(get("/bookList/mine"))
            .andExpect(status().isOk()).andExpect(jsonPath("$.code").value(1001));
        verifyNoInteractions(service);

        when(service.listMinePage(USER_ID, 1, 20)).thenReturn(new PageBean<>(1, 20, 0, List.of()));
        mockMvc.perform(get("/bookList/mine").header("Authorization", TOKEN))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.code").value(200));
        verify(service).listMinePage(USER_ID, 1, 20);
    }

    @Test
    void 书单详情_未登录时以null用户ID查询() throws Exception {
        BookListVO vo = new BookListVO();
        vo.setId(3L);
        when(service.detail(3L, null)).thenReturn(vo);
        mockMvc.perform(get("/bookList/detail").param("listId", "3"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.code").value(200))
            .andExpect(jsonPath("$.data.id").value(3));
        verify(service).detail(3L, null);
    }

    @Test
    void 书单详情_已登录时传递用户ID() throws Exception {
        when(service.detail(3L, USER_ID)).thenReturn(new BookListVO());
        mockMvc.perform(get("/bookList/detail")
                .header("Authorization", TOKEN).param("listId", "3"))
            .andExpect(status().isOk());
        verify(service).detail(3L, USER_ID);
    }

    @Test
    void 书单详情_缺少listId返回400() throws Exception {
        mockMvc.perform(get("/bookList/detail"))
            .andExpect(status().isBadRequest());
        verifyNoInteractions(service);
    }

    @Test
    void 创建书单_未登录返回错误码且已登录返回ID() throws Exception {
        mockMvc.perform(post("/bookList/create").param("listName", "我的书单"))
            .andExpect(status().isOk()).andExpect(jsonPath("$.code").value(1001));
        when(service.createBookList(USER_ID, "我的书单", "简介")).thenReturn(8L);
        mockMvc.perform(post("/bookList/create")
                .header("Authorization", TOKEN)
                .param("listName", "我的书单").param("description", "简介"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.data").value(8));
        verify(service).createBookList(USER_ID, "我的书单", "简介");
    }

    @Test
    void 更新书单_未登录返回错误码且已登录调用Service() throws Exception {
        mockMvc.perform(post("/bookList/update").param("listId", "8"))
            .andExpect(status().isOk()).andExpect(jsonPath("$.code").value(1001));
        mockMvc.perform(post("/bookList/update")
                .header("Authorization", TOKEN)
                .param("listId", "8").param("listName", "新名字").param("description", "新简介"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.code").value(200));
        verify(service).updateBookList(USER_ID, 8L, "新名字", "新简介");
    }

    @Test
    void 删除书单_未登录返回错误码且已登录调用Service() throws Exception {
        mockMvc.perform(post("/bookList/delete").param("listId", "8"))
            .andExpect(status().isOk()).andExpect(jsonPath("$.code").value(1001));
        mockMvc.perform(post("/bookList/delete")
                .header("Authorization", TOKEN).param("listId", "8"))
            .andExpect(status().isOk());
        verify(service).deleteBookList(USER_ID, 8L);
    }

    @Test
    void 加入书单_可选备注参数绑定() throws Exception {
        mockMvc.perform(post("/bookList/addBook")
                .header("Authorization", TOKEN)
                .param("listId", "8").param("bookId", "5").param("remark", "好看"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.code").value(200));
        verify(service).addBook(USER_ID, 8L, 5L, "好看");
    }

    @Test
    void 加入书单_未登录返回错误码() throws Exception {
        mockMvc.perform(post("/bookList/addBook").param("listId", "8").param("bookId", "5"))
            .andExpect(status().isOk()).andExpect(jsonPath("$.code").value(1001));
        verifyNoInteractions(service);
    }

    @Test
    void 移出书单_已登录与未登录路径() throws Exception {
        mockMvc.perform(post("/bookList/removeBook").param("listId", "8").param("bookId", "5"))
            .andExpect(status().isOk()).andExpect(jsonPath("$.code").value(1001));
        mockMvc.perform(post("/bookList/removeBook")
                .header("Authorization", TOKEN)
                .param("listId", "8").param("bookId", "5"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.code").value(200));
        verify(service).removeBook(USER_ID, 8L, 5L);
    }
}
