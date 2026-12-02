package com.java2nb.novel.controller;

import com.java2nb.novel.entity.BookComment;
import com.java2nb.novel.service.CommentService;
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
 * CommentController 集成测试：书评、回复与段评的筛选、详情、内容修改与删除。
 */
class CommentControllerIntegrationTest {

    private CommentService commentService;
    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        commentService = mock(CommentService.class);
        mockMvc = MockMvcBuilders.standaloneSetup(new CommentController(commentService))
            .setMessageConverters(new MappingJackson2HttpMessageConverter())
            .build();
    }

    @Test
    void 书评列表使用默认分页() throws Exception {
        when(commentService.commentList(null, null, 1, 10)).thenReturn(new PageBean<>(1, 10, 0, List.of()));

        mockMvc.perform(get("/comment/bookComment/list"))
            .andExpect(jsonPath("$.code").value(200));

        verify(commentService).commentList(null, null, 1, 10);
    }

    @Test
    void 书评列表按作品与关键字筛选() throws Exception {
        when(commentService.commentList(9L, "好看", 1, 10)).thenReturn(new PageBean<>(1, 10, 0, List.of()));

        mockMvc.perform(get("/comment/bookComment/list").param("bookId", "9").param("keyword", "好看"))
            .andExpect(jsonPath("$.code").value(200));

        verify(commentService).commentList(9L, "好看", 1, 10);
    }

    @Test
    void 书评详情按ID查询() throws Exception {
        mockMvc.perform(get("/comment/bookComment/get").param("id", "1"))
            .andExpect(jsonPath("$.code").value(200));

        verify(commentService).commentGet(1L);
    }

    @Test
    void 修改书评绑定表单() throws Exception {
        mockMvc.perform(post("/comment/bookComment/update").param("id", "1").param("commentContent", "已修正"))
            .andExpect(jsonPath("$.code").value(200));

        verify(commentService).commentUpdate(any(BookComment.class));
    }

    @Test
    void 删除与批量删除书评() throws Exception {
        mockMvc.perform(post("/comment/bookComment/remove").param("id", "1")).andExpect(jsonPath("$.code").value(200));
        mockMvc.perform(post("/comment/bookComment/batchRemove").param("ids", "1,2"))
            .andExpect(jsonPath("$.code").value(200));

        verify(commentService).commentRemove(1L);
        verify(commentService).commentBatchRemove("1,2");
    }

    @Test
    void 回复列表按书评筛选() throws Exception {
        when(commentService.commentReplyList(1L, null, 1, 10)).thenReturn(new PageBean<>(1, 10, 0, List.of()));

        mockMvc.perform(get("/comment/commentReply/list").param("commentId", "1"))
            .andExpect(jsonPath("$.code").value(200));

        verify(commentService).commentReplyList(1L, null, 1, 10);
    }

    @Test
    void 回复删除与批量删除() throws Exception {
        mockMvc.perform(post("/comment/commentReply/remove").param("id", "2")).andExpect(jsonPath("$.code").value(200));
        mockMvc.perform(post("/comment/commentReply/batchRemove").param("ids", "2,3"))
            .andExpect(jsonPath("$.code").value(200));

        verify(commentService).commentReplyRemove(2L);
        verify(commentService).commentReplyBatchRemove("2,3");
    }

    @Test
    void 段评列表与详情() throws Exception {
        when(commentService.paragraphList(9L, null, 1, 10)).thenReturn(new PageBean<>(1, 10, 0, List.of()));

        mockMvc.perform(get("/comment/paragraph/list").param("bookId", "9"))
            .andExpect(jsonPath("$.code").value(200));
        mockMvc.perform(get("/comment/paragraph/get").param("id", "3")).andExpect(jsonPath("$.code").value(200));

        verify(commentService).paragraphList(9L, null, 1, 10);
        verify(commentService).paragraphGet(3L);
    }

    @Test
    void 修改段评内容() throws Exception {
        mockMvc.perform(post("/comment/paragraph/update").param("id", "3").param("commentContent", "已修正"))
            .andExpect(jsonPath("$.code").value(200));

        verify(commentService).paragraphUpdate(3L, "已修正");
    }

    @Test
    void 段评删除与批量删除() throws Exception {
        mockMvc.perform(post("/comment/paragraph/remove").param("id", "3")).andExpect(jsonPath("$.code").value(200));
        mockMvc.perform(post("/comment/paragraph/batchRemove").param("ids", "3,4"))
            .andExpect(jsonPath("$.code").value(200));

        verify(commentService).paragraphRemove(3L);
        verify(commentService).paragraphBatchRemove("3,4");
    }
}
