package com.java2nb.novel.controller;

import com.java2nb.novel.core.bean.UserDetails;
import com.java2nb.novel.core.cache.CacheService;
import com.java2nb.novel.core.enums.ResponseStatus;
import com.java2nb.novel.core.utils.JwtTokenUtil;
import com.java2nb.novel.entity.Book;
import com.java2nb.novel.entity.BookIndex;
import com.java2nb.novel.entity.User;
import com.java2nb.novel.entity.UserBuyRecord;
import com.java2nb.novel.service.BookParagraphCommentService;
import com.java2nb.novel.service.BookService;
import com.java2nb.novel.service.UserService;
import io.github.xxyopen.model.page.PageBean;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.http.converter.json.MappingJackson2HttpMessageConverter;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/**
 * UserController 集成测试：MockMvc 覆盖登录/注册/刷新令牌、登录态校验、书架与阅读记录、
 * 个人信息更新（昵称冲突）、密码校验、章节购买时服务端补全字段。
 */
class UserControllerIntegrationTest {

    private CacheService cacheService;
    private UserService userService;
    private BookService bookService;
    private BookParagraphCommentService paragraphCommentService;
    private JwtTokenUtil jwtTokenUtil;
    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        cacheService = mock(CacheService.class);
        userService = mock(UserService.class);
        bookService = mock(BookService.class);
        paragraphCommentService = mock(BookParagraphCommentService.class);
        jwtTokenUtil = mock(JwtTokenUtil.class);

        UserController controller = new UserController(cacheService, userService, bookService,
            paragraphCommentService);
        controller.setJwtTokenUtil(jwtTokenUtil);

        mockMvc = MockMvcBuilders.standaloneSetup(controller)
            .setMessageConverters(new MappingJackson2HttpMessageConverter())
            .build();
    }

    private UserDetails details(Long id, String nickName) {
        UserDetails d = new UserDetails();
        d.setId(id);
        d.setUsername("tester");
        d.setNickName(nickName);
        return d;
    }

    // ---------- 登录 / 注册 / 刷新令牌 ----------

    @Test
    void 登录成功返回token() throws Exception {
        UserDetails d = details(1L, "书虫");
        when(userService.login(any(User.class))).thenReturn(d);
        when(jwtTokenUtil.generateToken(d)).thenReturn("tk-1");

        mockMvc.perform(post("/user/login").param("username", "tester").param("password", "pwd"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.code").value(200))
            .andExpect(jsonPath("$.data.token").value("tk-1"));

        ArgumentCaptor<User> captor = ArgumentCaptor.forClass(User.class);
        verify(userService).login(captor.capture());
        assertEquals("tester", captor.getValue().getUsername());
        assertEquals("pwd", captor.getValue().getPassword());
    }

    @Test
    void 注册验证码错误返回验证码错误码() throws Exception {
        when(cacheService.get(anyString())).thenReturn("8888");

        mockMvc.perform(post("/user/register").param("username", "13812345678").param("password", "pwd123")
                .param("velCode", "1234"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.code").value(ResponseStatus.VEL_CODE_ERROR.getCode()));

        verify(userService, never()).register(any());
    }

    @Test
    void 注册成功签发token并清除验证码() throws Exception {
        when(cacheService.get(anyString())).thenReturn("1234");
        UserDetails d = details(2L, "新用户");
        when(userService.register(any(User.class))).thenReturn(d);
        when(jwtTokenUtil.generateToken(d)).thenReturn("tk-new");

        mockMvc.perform(post("/user/register").param("username", "13812345678").param("password", "pwd123")
                .param("velCode", "1234"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.data.token").value("tk-new"));

        verify(cacheService).del(anyString());
    }

    @Test
    void 刷新令牌可刷新时返回新token与用户信息() throws Exception {
        when(jwtTokenUtil.canRefresh("old-tk")).thenReturn(true);
        when(jwtTokenUtil.refreshToken("old-tk")).thenReturn("new-tk");
        when(jwtTokenUtil.getUserDetailsFromToken("new-tk")).thenReturn(details(3L, "老读者"));

        mockMvc.perform(post("/user/refreshToken").header("Authorization", "old-tk"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.data.token").value("new-tk"))
            .andExpect(jsonPath("$.data.username").value("tester"))
            .andExpect(jsonPath("$.data.nickName").value("老读者"));
    }

    @Test
    void 刷新令牌不可刷新时返回未登录() throws Exception {
        when(jwtTokenUtil.canRefresh("old-tk")).thenReturn(false);

        mockMvc.perform(post("/user/refreshToken").header("Authorization", "old-tk"))
            .andExpect(jsonPath("$.code").value(ResponseStatus.NO_LOGIN.getCode()));

        verify(jwtTokenUtil, never()).refreshToken(anyString());
    }

    // ---------- 登录态校验 ----------

    @Test
    void 无令牌访问书架接口返回未登录() throws Exception {
        mockMvc.perform(get("/user/queryIsInShelf").param("bookId", "9"))
            .andExpect(jsonPath("$.code").value(ResponseStatus.NO_LOGIN.getCode()));

        verifyNoInteractions(userService);
    }

    @Test
    void 已登录查询是否在书架() throws Exception {
        when(jwtTokenUtil.getUserDetailsFromToken("tk")).thenReturn(details(1L, "书虫"));
        when(userService.queryIsInShelf(1L, 9L)).thenReturn(true);

        mockMvc.perform(get("/user/queryIsInShelf").param("bookId", "9").header("Authorization", "tk"))
            .andExpect(jsonPath("$.code").value(200))
            .andExpect(jsonPath("$.data").value(true));

        verify(userService).queryIsInShelf(1L, 9L);
    }

    @Test
    void 加入书架调用服务并返回成功() throws Exception {
        when(jwtTokenUtil.getUserDetailsFromToken("tk")).thenReturn(details(1L, "书虫"));

        mockMvc.perform(post("/user/addToBookShelf").param("bookId", "9").param("preContentId", "3")
                .header("Authorization", "tk"))
            .andExpect(jsonPath("$.code").value(200));

        verify(userService).addToBookShelf(1L, 9L, 3L);
    }

    @Test
    void 移出书架使用路径变量() throws Exception {
        when(jwtTokenUtil.getUserDetailsFromToken("tk")).thenReturn(details(1L, "书虫"));

        mockMvc.perform(delete("/user/removeFromBookShelf/9").header("Authorization", "tk"))
            .andExpect(jsonPath("$.code").value(200));

        verify(userService).removeFromBookShelf(1L, 9L);
    }

    @Test
    void 书架分页使用默认分页参数() throws Exception {
        when(jwtTokenUtil.getUserDetailsFromToken("tk")).thenReturn(details(1L, "书虫"));
        when(userService.listBookShelfByPage(1L, 1, 10)).thenReturn(new PageBean<>(1, 10, 0, List.of()));

        mockMvc.perform(get("/user/listBookShelfByPage").header("Authorization", "tk"))
            .andExpect(jsonPath("$.code").value(200));

        verify(userService).listBookShelfByPage(1L, 1, 10);
    }

    @Test
    void 阅读记录分页传入自定义参数() throws Exception {
        when(jwtTokenUtil.getUserDetailsFromToken("tk")).thenReturn(details(1L, "书虫"));
        when(userService.listReadHistoryByPage(1L, 2, 20)).thenReturn(new PageBean<>(2, 20, 0, List.of()));

        mockMvc.perform(get("/user/listReadHistoryByPage").param("curr", "2").param("limit", "20")
                .header("Authorization", "tk"))
            .andExpect(jsonPath("$.code").value(200));

        verify(userService).listReadHistoryByPage(1L, 2, 20);
    }

    @Test
    void 添加阅读记录调用服务() throws Exception {
        when(jwtTokenUtil.getUserDetailsFromToken("tk")).thenReturn(details(1L, "书虫"));

        mockMvc.perform(post("/user/addReadHistory").param("bookId", "9").param("preContentId", "4")
                .header("Authorization", "tk"))
            .andExpect(jsonPath("$.code").value(200));

        verify(userService).addReadHistory(1L, 9L, 4L);
    }

    @Test
    void 提交反馈调用服务() throws Exception {
        when(jwtTokenUtil.getUserDetailsFromToken("tk")).thenReturn(details(1L, "书虫"));

        mockMvc.perform(post("/user/addFeedBack").param("content", "章节乱码").header("Authorization", "tk"))
            .andExpect(jsonPath("$.code").value(200));

        verify(userService).addFeedBack(1L, "章节乱码");
    }

    @Test
    void 我的反馈分页默认每页5条() throws Exception {
        when(jwtTokenUtil.getUserDetailsFromToken("tk")).thenReturn(details(1L, "书虫"));
        when(userService.listUserFeedBackByPage(1L, 1, 5)).thenReturn(new PageBean<>(1, 5, 0, List.of()));

        mockMvc.perform(get("/user/listUserFeedBackByPage").header("Authorization", "tk"))
            .andExpect(jsonPath("$.code").value(200));

        verify(userService).listUserFeedBackByPage(1L, 1, 5);
    }

    @Test
    void 查询个人信息返回服务结果() throws Exception {
        when(jwtTokenUtil.getUserDetailsFromToken("tk")).thenReturn(details(1L, "书虫"));
        when(userService.userInfo(1L)).thenReturn(new User());

        mockMvc.perform(get("/user/userInfo").header("Authorization", "tk"))
            .andExpect(jsonPath("$.code").value(200));

        verify(userService).userInfo(1L);
    }

    // ---------- 个人信息 / 密码 ----------

    @Test
    void 更新昵称重复时返回昵称已存在() throws Exception {
        when(jwtTokenUtil.getUserDetailsFromToken("tk")).thenReturn(details(1L, "旧昵称"));
        when(userService.checkNickName("新昵称")).thenReturn(true);

        mockMvc.perform(post("/user/updateUserInfo").param("nickName", "新昵称").header("Authorization", "tk"))
            .andExpect(jsonPath("$.code").value(ResponseStatus.NICKNAME_EXIST.getCode()));

        verify(userService, never()).updateUserInfo(anyLong(), any());
    }

    @Test
    void 更新昵称成功后重新签发token() throws Exception {
        UserDetails d = details(1L, "旧昵称");
        when(jwtTokenUtil.getUserDetailsFromToken("tk")).thenReturn(d);
        when(userService.checkNickName("新昵称")).thenReturn(false);
        when(jwtTokenUtil.generateToken(d)).thenReturn("tk-renewed");

        mockMvc.perform(post("/user/updateUserInfo").param("nickName", "新昵称").header("Authorization", "tk"))
            .andExpect(jsonPath("$.data.token").value("tk-renewed"));

        verify(userService).updateUserInfo(eq(1L), any(User.class));
        assertEquals("新昵称", d.getNickName());
    }

    @Test
    void 更新信息昵称未变化时不重签token() throws Exception {
        when(jwtTokenUtil.getUserDetailsFromToken("tk")).thenReturn(details(1L, "书虫"));

        mockMvc.perform(post("/user/updateUserInfo").param("nickName", "书虫").header("Authorization", "tk"))
            .andExpect(jsonPath("$.code").value(200))
            .andExpect(jsonPath("$.data").doesNotExist());

        verify(jwtTokenUtil, never()).generateToken(any());
        verify(userService, never()).checkNickName(anyString());
    }

    @Test
    void 两次新密码不一致返回密码不一致() throws Exception {
        when(jwtTokenUtil.getUserDetailsFromToken("tk")).thenReturn(details(1L, "书虫"));

        mockMvc.perform(post("/user/updatePassword").param("oldPassword", "old")
                .param("newPassword1", "a123456").param("newPassword2", "b123456").header("Authorization", "tk"))
            .andExpect(jsonPath("$.code").value(ResponseStatus.TWO_PASSWORD_DIFF.getCode()));

        verify(userService, never()).updatePassword(anyLong(), anyString(), anyString());
    }

    @Test
    void 新密码为空返回密码不一致() throws Exception {
        when(jwtTokenUtil.getUserDetailsFromToken("tk")).thenReturn(details(1L, "书虫"));

        mockMvc.perform(post("/user/updatePassword").param("oldPassword", "old")
                .param("newPassword1", "").param("newPassword2", "").header("Authorization", "tk"))
            .andExpect(jsonPath("$.code").value(ResponseStatus.TWO_PASSWORD_DIFF.getCode()));
    }

    @Test
    void 修改密码成功调用服务() throws Exception {
        when(jwtTokenUtil.getUserDetailsFromToken("tk")).thenReturn(details(1L, "书虫"));

        mockMvc.perform(post("/user/updatePassword").param("oldPassword", "old")
                .param("newPassword1", "n123456").param("newPassword2", "n123456").header("Authorization", "tk"))
            .andExpect(jsonPath("$.code").value(200));

        verify(userService).updatePassword(1L, "old", "n123456");
    }

    // ---------- 我的书评 / 段评 ----------

    @Test
    void 我的书评分页默认每页5条() throws Exception {
        when(jwtTokenUtil.getUserDetailsFromToken("tk")).thenReturn(details(1L, "书虫"));
        when(bookService.listCommentByPage(eq(1L), isNull(), eq(1), eq(5)))
            .thenReturn(new PageBean<>(1, 5, 0, List.of()));

        mockMvc.perform(get("/user/listCommentByPage").header("Authorization", "tk"))
            .andExpect(jsonPath("$.code").value(200));

        verify(bookService).listCommentByPage(1L, null, 1, 5);
    }

    @Test
    void 我的段评分页默认每页10条() throws Exception {
        when(jwtTokenUtil.getUserDetailsFromToken("tk")).thenReturn(details(1L, "书虫"));
        when(paragraphCommentService.listMyParagraphCommentByPage(1L, 1, 10))
            .thenReturn(new PageBean<>(1, 10, 0, List.of()));

        mockMvc.perform(get("/user/listParagraphCommentByPage").header("Authorization", "tk"))
            .andExpect(jsonPath("$.code").value(200));

        verify(paragraphCommentService).listMyParagraphCommentByPage(1L, 1, 10);
    }

    // ---------- 章节购买 ----------

    @Test
    void 购买章节时服务端补全书名章节名与价格() throws Exception {
        when(jwtTokenUtil.getUserDetailsFromToken("tk")).thenReturn(details(1L, "书虫"));

        BookIndex index = new BookIndex();
        index.setId(77L);
        index.setBookId(9L);
        index.setIndexName("第一章 起风");
        index.setBookPrice(15);
        when(bookService.queryBookIndex(77L)).thenReturn(index);

        Book book = new Book();
        book.setId(9L);
        book.setBookName("长夜行");
        when(bookService.queryBookDetail(9L)).thenReturn(book);

        mockMvc.perform(post("/user/buyBookIndex").param("bookIndexId", "77").header("Authorization", "tk"))
            .andExpect(jsonPath("$.code").value(200));

        ArgumentCaptor<UserBuyRecord> captor = ArgumentCaptor.forClass(UserBuyRecord.class);
        verify(userService).buyBookIndex(eq(1L), captor.capture());
        UserBuyRecord record = captor.getValue();
        assertEquals(9L, record.getBookId());
        assertEquals("长夜行", record.getBookName());
        assertEquals("第一章 起风", record.getBookIndexName());
        assertEquals(15, record.getBuyAmount());
    }

    @Test
    void 购买章节时小说不存在书名留空() throws Exception {
        when(jwtTokenUtil.getUserDetailsFromToken("tk")).thenReturn(details(1L, "书虫"));

        BookIndex index = new BookIndex();
        index.setId(77L);
        index.setBookId(9L);
        index.setIndexName("第一章 起风");
        when(bookService.queryBookIndex(77L)).thenReturn(index);
        when(bookService.queryBookDetail(9L)).thenReturn(null);

        mockMvc.perform(post("/user/buyBookIndex").param("bookIndexId", "77").header("Authorization", "tk"))
            .andExpect(jsonPath("$.code").value(200));

        ArgumentCaptor<UserBuyRecord> captor = ArgumentCaptor.forClass(UserBuyRecord.class);
        verify(userService).buyBookIndex(eq(1L), captor.capture());
        assertNull(captor.getValue().getBookName());
    }
}
