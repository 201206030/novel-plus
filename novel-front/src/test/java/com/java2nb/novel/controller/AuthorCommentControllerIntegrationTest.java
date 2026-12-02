package com.java2nb.novel.controller;

import com.java2nb.novel.core.bean.UserDetails;
import com.java2nb.novel.core.utils.JwtTokenUtil;
import com.java2nb.novel.entity.Author;
import com.java2nb.novel.entity.Book;
import com.java2nb.novel.service.AuthorCommentService;
import com.java2nb.novel.service.AuthorService;
import io.github.xxyopen.web.exception.BusinessException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.converter.json.MappingJackson2HttpMessageConverter;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/**
 * AuthorCommentController 集成测试：6 个作家端评论管理端点的参数绑定、作者归属与错误路径。
 */
class AuthorCommentControllerIntegrationTest {

    private static final String TOKEN = "test-token";
    private static final Long USER_ID = 1001L;
    private static final Long AUTHOR_ID = 2002L;

    private AuthorCommentService service;
    private AuthorService authorService;
    private JwtTokenUtil jwtTokenUtil;
    private Author author;
    private AuthorCommentController controller;
    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        service = mock(AuthorCommentService.class);
        authorService = mock(AuthorService.class);
        jwtTokenUtil = mock(JwtTokenUtil.class);

        UserDetails user = new UserDetails();
        user.setId(USER_ID);
        when(jwtTokenUtil.getUserDetailsFromToken(TOKEN)).thenReturn(user);

        author = new Author();
        author.setId(AUTHOR_ID);
        author.setStatus((byte) 0);
        when(authorService.queryAuthor(USER_ID)).thenReturn(author);

        controller = new AuthorCommentController(service, authorService);
        controller.setJwtTokenUtil(jwtTokenUtil);
        mockMvc = MockMvcBuilders.standaloneSetup(controller)
            .setMessageConverters(new MappingJackson2HttpMessageConverter())
            .build();
    }

    private MockHttpServletRequest loggedInRequest() {
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.addHeader("Authorization", TOKEN);
        return request;
    }

    @Test
    void 作品列表_返回当前作者名下作品() throws Exception {
        Book book = new Book();
        book.setId(11L);
        book.setBookName("我的作品");
        when(service.listMyBooks(AUTHOR_ID)).thenReturn(List.of(book));
        mockMvc.perform(get("/author/comment/bookList").header("Authorization", TOKEN))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.code").value(200))
            .andExpect(jsonPath("$.data[0].bookName").value("我的作品"));
        verify(service).listMyBooks(AUTHOR_ID);
    }

    @Test
    void 回复列表_使用默认分页参数() throws Exception {
        when(service.listBookReplies(AUTHOR_ID, 7L, 1, 20))
            .thenReturn(new io.github.xxyopen.model.page.PageBean<>(1, 20, 0, List.of()));
        mockMvc.perform(get("/author/comment/replyList")
                .header("Authorization", TOKEN).param("commentId", "7"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.code").value(200));
        verify(service).listBookReplies(AUTHOR_ID, 7L, 1, 20);
    }

    @Test
    void 回复列表_显式分页参数生效且缺少commentId返回400() throws Exception {
        when(service.listBookReplies(AUTHOR_ID, 7L, 3, 50))
            .thenReturn(new io.github.xxyopen.model.page.PageBean<>(3, 50, 0, List.of()));
        mockMvc.perform(get("/author/comment/replyList")
                .header("Authorization", TOKEN)
                .param("commentId", "7").param("curr", "3").param("limit", "50"))
            .andExpect(status().isOk());
        verify(service).listBookReplies(AUTHOR_ID, 7L, 3, 50);

        mockMvc.perform(get("/author/comment/replyList").header("Authorization", TOKEN))
            .andExpect(status().isBadRequest());
    }

    @Test
    void 书评分页_使用默认分页参数() throws Exception {
        when(service.listBookComments(AUTHOR_ID, 9L, 1, 10))
            .thenReturn(new io.github.xxyopen.model.page.PageBean<>(1, 10, 0, List.of()));
        mockMvc.perform(get("/author/comment/bookPage")
                .header("Authorization", TOKEN).param("bookId", "9"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.code").value(200));
        verify(service).listBookComments(AUTHOR_ID, 9L, 1, 10);
    }

    @Test
    void 段评分页_显式分页参数绑定() throws Exception {
        when(service.listParagraphComments(AUTHOR_ID, 9L, 2, 15))
            .thenReturn(new io.github.xxyopen.model.page.PageBean<>(2, 15, 0, List.of()));
        mockMvc.perform(get("/author/comment/paragraphPage")
                .header("Authorization", TOKEN)
                .param("bookId", "9").param("curr", "2").param("limit", "15"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.code").value(200));
        verify(service).listParagraphComments(AUTHOR_ID, 9L, 2, 15);
    }

    @Test
    void 回复书评_正常路径传递用户与作者ID() throws Exception {
        mockMvc.perform(post("/author/comment/replyBook")
                .header("Authorization", TOKEN)
                .param("commentId", "7").param("content", "感谢支持"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.code").value(200));
        verify(service).replyBookComment(USER_ID, AUTHOR_ID, 7L, "感谢支持");
    }

    @Test
    void 回复段评_携带可选被回复人参数() throws Exception {
        mockMvc.perform(post("/author/comment/replyParagraph")
                .header("Authorization", TOKEN)
                .param("rootId", "12").param("content", "已收到")
                .param("replyUserId", "33").param("replyUserName", "读者"))
            .andExpect(status().isOk());
        verify(service).replyParagraphComment(USER_ID, AUTHOR_ID, 12L, "已收到", 33L, "读者");
    }

    @Test
    void 回复段评_缺少可选参数时传null() throws Exception {
        mockMvc.perform(post("/author/comment/replyParagraph")
                .header("Authorization", TOKEN)
                .param("rootId", "12").param("content", "已收到"))
            .andExpect(status().isOk());
        verify(service).replyParagraphComment(USER_ID, AUTHOR_ID, 12L, "已收到", null, null);
    }

    @Test
    void 回复段评_缺少rootId返回400() throws Exception {
        mockMvc.perform(post("/author/comment/replyParagraph")
                .header("Authorization", TOKEN).param("content", "已收到"))
            .andExpect(status().isBadRequest());
        verifyNoInteractions(service);
    }

    @Test
    void 未登录访问_作品列表抛出未登录异常() {
        assertThrows(BusinessException.class, () -> controller.bookList(new MockHttpServletRequest()));
        verifyNoInteractions(service);
    }

    @Test
    void 封禁作者访问_回复书评抛出作者状态异常() {
        author.setStatus((byte) 1);
        assertThrows(BusinessException.class,
            () -> controller.replyBook(1L, "内容", loggedInRequest()));
        verifyNoInteractions(service);
    }

    @Test
    void 作者记录不存在_段评列表抛出作者状态异常() {
        when(authorService.queryAuthor(USER_ID)).thenReturn(null);
        assertThrows(BusinessException.class,
            () -> controller.paragraphPage(1L, 1, 10, loggedInRequest()));
    }

    @Test
    void Service异常_不被Controller吞掉() {
        when(service.listMyBooks(AUTHOR_ID)).thenThrow(new RuntimeException("db down"));
        assertThrows(RuntimeException.class, () -> controller.bookList(loggedInRequest()));
    }
}
