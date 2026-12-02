package com.java2nb.novel.controller;

import com.java2nb.novel.core.bean.UserDetails;
import com.java2nb.novel.core.utils.JwtTokenUtil;
import com.java2nb.novel.entity.Book;
import com.java2nb.novel.entity.BookComment;
import com.java2nb.novel.entity.BookContent;
import com.java2nb.novel.entity.BookIndex;
import com.java2nb.novel.service.BookContentService;
import com.java2nb.novel.service.BookParagraphCommentService;
import com.java2nb.novel.service.BookService;
import com.java2nb.novel.service.IpLocationService;
import com.java2nb.novel.service.LikeService;
import com.java2nb.novel.service.UserService;
import com.java2nb.novel.vo.BookSpVO;
import io.github.xxyopen.model.page.PageBean;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.http.converter.json.MappingJackson2HttpMessageConverter;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/**
 * BookController 集成测试：首页榜单、搜索、章节正文可见性/购买判断、评论与段评端点。
 */
class BookControllerIntegrationTest {

    private static final String TOKEN = "test-token";
    private static final Long USER_ID = 1001L;

    private BookService bookService;
    private BookContentService contentService;
    private IpLocationService ipLocationService;
    private LikeService likeService;
    private BookParagraphCommentService paragraphService;
    private UserService userService;
    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        bookService = mock(BookService.class);
        contentService = mock(BookContentService.class);
        ipLocationService = mock(IpLocationService.class);
        likeService = mock(LikeService.class);
        paragraphService = mock(BookParagraphCommentService.class);
        userService = mock(UserService.class);
        JwtTokenUtil jwtTokenUtil = mock(JwtTokenUtil.class);

        UserDetails user = new UserDetails();
        user.setId(USER_ID);
        when(jwtTokenUtil.getUserDetailsFromToken(TOKEN)).thenReturn(user);

        BookController controller = new BookController(bookService, Map.of("local", contentService),
            ipLocationService, likeService, paragraphService, userService);
        controller.setJwtTokenUtil(jwtTokenUtil);
        mockMvc = MockMvcBuilders.standaloneSetup(controller)
            .setMessageConverters(new MappingJackson2HttpMessageConverter())
            .build();
    }

    private BookIndex visibleIndex(Byte isVip) {
        BookIndex index = new BookIndex();
        index.setId(33L);
        index.setBookId(5L);
        index.setIndexNum(1);
        index.setIndexName("第一章");
        index.setIsVip(isVip);
        index.setBookPrice(10);
        index.setStorageType("local");
        return index;
    }

    @Test
    void 首页设置_返回Service数据() throws Exception {
        when(bookService.listBookSettingVO()).thenReturn(Map.of("推荐", List.of()));
        mockMvc.perform(get("/book/listBookSetting"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.code").value(200))
            .andExpect(jsonPath("$.data.推荐").exists());
    }

    @Test
    void 点击榜与新书榜_均返回列表() throws Exception {
        when(bookService.listClickRank()).thenReturn(List.of());
        when(bookService.listNewRank()).thenReturn(List.of());
        mockMvc.perform(get("/book/listClickRank"))
            .andExpect(status().isOk()).andExpect(jsonPath("$.code").value(200));
        mockMvc.perform(get("/book/listNewRank"))
            .andExpect(status().isOk()).andExpect(jsonPath("$.code").value(200));
        verify(bookService).listClickRank();
        verify(bookService).listNewRank();
    }

    @Test
    void 更新榜与分类列表_均返回列表() throws Exception {
        when(bookService.listUpdateRank()).thenReturn(List.of());
        when(bookService.listBookCategory()).thenReturn(List.of());
        mockMvc.perform(get("/book/listUpdateRank"))
            .andExpect(status().isOk()).andExpect(jsonPath("$.code").value(200));
        mockMvc.perform(get("/book/listBookCategory"))
            .andExpect(status().isOk()).andExpect(jsonPath("$.code").value(200));
    }

    @Test
    void 分页搜索_默认与显式分页参数绑定() throws Exception {
        when(bookService.searchByPage(any(BookSpVO.class), eq(1), eq(20)))
            .thenReturn(new PageBean<>(1, 20, 0, List.of()));
        mockMvc.perform(get("/book/searchByPage").param("keyword", "玄幻"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.code").value(200));
        ArgumentCaptor<BookSpVO> captor = ArgumentCaptor.forClass(BookSpVO.class);
        verify(bookService).searchByPage(captor.capture(), eq(1), eq(20));
        assertEquals("玄幻", captor.getValue().getKeyword());

        when(bookService.searchByPage(any(BookSpVO.class), eq(2), eq(5)))
            .thenReturn(new PageBean<>(2, 5, 0, List.of()));
        mockMvc.perform(get("/book/searchByPage").param("curr", "2").param("limit", "5"))
            .andExpect(status().isOk());
        verify(bookService).searchByPage(any(BookSpVO.class), eq(2), eq(5));
    }

    @Test
    void 小说详情_路径变量绑定() throws Exception {
        Book book = new Book();
        book.setId(7L);
        book.setBookName("测试小说");
        when(bookService.queryOnlineBookDetail(7L)).thenReturn(book);
        mockMvc.perform(get("/book/queryBookDetail/7"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.data.bookName").value("测试小说"));
        verify(bookService).queryOnlineBookDetail(7L);
    }

    @Test
    void 排行榜_默认类型与条数可绑定() throws Exception {
        when(bookService.listRank((byte) 0, 30)).thenReturn(List.of());
        mockMvc.perform(get("/book/listRank"))
            .andExpect(status().isOk()).andExpect(jsonPath("$.code").value(200));
        verify(bookService).listRank((byte) 0, 30);

        when(bookService.listRank((byte) 2, 10)).thenReturn(List.of());
        mockMvc.perform(get("/book/listRank").param("type", "2").param("limit", "10"))
            .andExpect(status().isOk());
        verify(bookService).listRank((byte) 2, 10);
    }

    @Test
    void 增加点击数_绑定bookId() throws Exception {
        mockMvc.perform(post("/book/addVisitCount").param("bookId", "5"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.code").value(200));
        verify(bookService).addVisitCount(5L, 1);
    }

    @Test
    void 章节相关信息_目录数与正文截断至42字() throws Exception {
        when(bookService.queryIndexCount(5L)).thenReturn(3L);
        when(bookService.queryBookIndex(33L)).thenReturn(visibleIndex((byte) 0));
        BookContent content = new BookContent();
        content.setContent("1234567890".repeat(6) + "多余内容");
        when(contentService.queryBookContent(5L, 33L)).thenReturn(content);
        mockMvc.perform(get("/book/queryBookIndexAbout")
                .param("bookId", "5").param("lastBookIndexId", "33"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.data.bookIndexCount").value(3))
            .andExpect(jsonPath("$.data.lastBookContent").value("1234567890".repeat(4) + "12"));
        verify(contentService).queryBookContent(5L, 33L);
    }

    @Test
    void 同类推荐_绑定catId() throws Exception {
        when(bookService.listRecBookByCatId(3)).thenReturn(List.of());
        mockMvc.perform(get("/book/listRecBookByCatId").param("catId", "3"))
            .andExpect(status().isOk());
        verify(bookService).listRecBookByCatId(3);
    }

    @Test
    void 读者端章节正文_普通章节返回完整内容() throws Exception {
        when(bookService.queryBookIndex(33L)).thenReturn(visibleIndex((byte) 0));
        when(bookService.queryOnlineBookDetail(5L)).thenReturn(new Book());
        when(bookService.queryPreBookIndexId(5L, 1)).thenReturn(32L);
        when(bookService.queryNextBookIndexId(5L, 1)).thenReturn(34L);
        BookContent content = new BookContent();
        content.setContent("正文内容");
        when(contentService.queryBookContent(5L, 33L)).thenReturn(content);

        mockMvc.perform(get("/book/queryBookIndexContent/33"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.code").value(200))
            .andExpect(jsonPath("$.data.bookId").value(5))
            .andExpect(jsonPath("$.data.indexName").value("第一章"))
            .andExpect(jsonPath("$.data.needBuy").value(false))
            .andExpect(jsonPath("$.data.content").value("正文内容"))
            .andExpect(jsonPath("$.data.preBookIndexId").value(32))
            .andExpect(jsonPath("$.data.nextBookIndexId").value(34));
    }

    @Test
    void 读者端章节正文_章节不存在返回业务错误码() throws Exception {
        when(bookService.queryBookIndex(99L)).thenThrow(new RuntimeException("not found"));
        mockMvc.perform(get("/book/queryBookIndexContent/99"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.code").value(5002));
        verify(bookService, never()).queryOnlineBookDetail(anyLong());
    }

    @Test
    void 读者端章节正文_草稿章节对读者不可见() throws Exception {
        BookIndex draft = visibleIndex((byte) 0);
        draft.setStatus((byte) 0);
        when(bookService.queryBookIndex(33L)).thenReturn(draft);
        mockMvc.perform(get("/book/queryBookIndexContent/33"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.code").value(5002));
        verifyNoInteractions(contentService);
    }

    @Test
    void 读者端章节正文_VIP章节未登录需要购买且不返回内容() throws Exception {
        when(bookService.queryBookIndex(33L)).thenReturn(visibleIndex((byte) 1));
        when(bookService.queryOnlineBookDetail(5L)).thenReturn(new Book());
        mockMvc.perform(get("/book/queryBookIndexContent/33"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.data.needBuy").value(true))
            .andExpect(jsonPath("$.data.content").doesNotExist());
        verifyNoInteractions(contentService);
    }

    @Test
    void 读者端章节正文_已登录未购买仍需购买() throws Exception {
        when(bookService.queryBookIndex(33L)).thenReturn(visibleIndex((byte) 1));
        when(bookService.queryOnlineBookDetail(5L)).thenReturn(new Book());
        when(userService.queryIsBuyBookIndex(USER_ID, 33L)).thenReturn(false);
        mockMvc.perform(get("/book/queryBookIndexContent/33").header("Authorization", TOKEN))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.data.needBuy").value(true));
        verifyNoInteractions(contentService);
    }

    @Test
    void 读者端章节正文_已购买返回正文() throws Exception {
        when(bookService.queryBookIndex(33L)).thenReturn(visibleIndex((byte) 1));
        when(bookService.queryOnlineBookDetail(5L)).thenReturn(new Book());
        when(userService.queryIsBuyBookIndex(USER_ID, 33L)).thenReturn(true);
        BookContent content = new BookContent();
        content.setContent("已购正文");
        when(contentService.queryBookContent(5L, 33L)).thenReturn(content);
        mockMvc.perform(get("/book/queryBookIndexContent/33").header("Authorization", TOKEN))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.data.needBuy").value(false))
            .andExpect(jsonPath("$.data.content").value("已购正文"));
    }

    @Test
    void 评论分页_默认与显式参数绑定() throws Exception {
        when(bookService.listCommentByPage(isNull(), eq(5L), eq(1), eq(5)))
            .thenReturn(new PageBean<>(1, 5, 0, List.of()));
        mockMvc.perform(get("/book/listCommentByPage").param("bookId", "5"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.code").value(200));
        verify(bookService).listCommentByPage(null, 5L, 1, 5);

        when(bookService.listCommentReplyByPage(isNull(), eq(7L), eq(2), eq(10)))
            .thenReturn(new PageBean<>(2, 10, 0, List.of()));
        mockMvc.perform(get("/book/listCommentReplyByPage")
                .param("commentId", "7").param("curr", "2").param("limit", "10"))
            .andExpect(status().isOk());
        verify(bookService).listCommentReplyByPage(null, 7L, 2, 10);
    }

    @Test
    void 新增评价_未登录返回错误码且已登录写入IP属地() throws Exception {
        mockMvc.perform(post("/book/addBookComment").param("bookId", "5").param("commentContent", "好评"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.code").value(1001));
        verifyNoInteractions(bookService);

        when(ipLocationService.getLocation(anyString())).thenReturn("北京");
        mockMvc.perform(post("/book/addBookComment")
                .header("Authorization", TOKEN)
                .param("bookId", "5").param("commentContent", "好评"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.code").value(200));
        ArgumentCaptor<BookComment> captor = ArgumentCaptor.forClass(BookComment.class);
        verify(bookService).addBookComment(eq(USER_ID), captor.capture());
        assertEquals("北京", captor.getValue().getLocation());
    }

    @Test
    void 评价点赞与点踩_未登录返回错误码_已登录返回点赞数() throws Exception {
        mockMvc.perform(post("/book/toggleCommentLike").param("commentId", "7"))
            .andExpect(status().isOk()).andExpect(jsonPath("$.code").value(1001));
        when(likeService.toggleCommentLike(7L, USER_ID)).thenReturn(5L);
        when(likeService.toggleCommentUnLike(7L, USER_ID)).thenReturn(2L);
        mockMvc.perform(post("/book/toggleCommentLike")
                .header("Authorization", TOKEN).param("commentId", "7"))
            .andExpect(status().isOk()).andExpect(jsonPath("$.data").value(5));
        mockMvc.perform(post("/book/toggleCommentUnLike")
                .header("Authorization", TOKEN).param("commentId", "7"))
            .andExpect(status().isOk()).andExpect(jsonPath("$.data").value(2));
    }

    @Test
    void 段评_查询计数与列表并校验新增回复端点() throws Exception {
        when(paragraphService.listParagraphCommentCounts(33L)).thenReturn(Map.of(1, 2));
        mockMvc.perform(get("/book/listParagraphCommentCounts").param("bookIndexId", "33"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.data.1").value(2));
        when(paragraphService.listParagraphComment(33L, 1)).thenReturn(List.of());
        mockMvc.perform(get("/book/listParagraphComment")
                .param("bookIndexId", "33").param("paragraphIdx", "1"))
            .andExpect(status().isOk()).andExpect(jsonPath("$.code").value(200));

        mockMvc.perform(post("/book/addParagraphComment")
                .param("bookIndexId", "33").param("paragraphIdx", "1"))
            .andExpect(status().isOk()).andExpect(jsonPath("$.code").value(1001));
        mockMvc.perform(post("/book/addCommentReply").param("commentId", "7"))
            .andExpect(status().isOk()).andExpect(jsonPath("$.code").value(1001));
        mockMvc.perform(post("/book/toggleReplyLike").param("replyId", "9"))
            .andExpect(status().isOk()).andExpect(jsonPath("$.code").value(1001));
        mockMvc.perform(post("/book/toggleReplyUnLike").param("replyId", "9"))
            .andExpect(status().isOk()).andExpect(jsonPath("$.code").value(1001));
    }

    @Test
    void 最新目录与目录分页_默认参数绑定() throws Exception {
        when(bookService.queryIndexList(5L, "index_num desc", 1, 10)).thenReturn(List.of());
        mockMvc.perform(get("/book/queryNewIndexList").param("bookId", "5"))
            .andExpect(status().isOk()).andExpect(jsonPath("$.code").value(200));
        verify(bookService).queryIndexList(5L, "index_num desc", 1, 10);

        when(bookService.queryIndexList(5L, "index_num asc", 2, 3)).thenReturn(List.of());
        mockMvc.perform(get("/book/queryIndexList")
                .param("bookId", "5").param("curr", "2").param("limit", "3")
                .param("orderBy", "index_num asc"))
            .andExpect(status().isOk()).andExpect(jsonPath("$.code").value(200));
        verify(bookService).queryIndexList(5L, "index_num asc", 2, 3);
    }

    @Test
    void 未登录访问点赞接口_不调用Service() throws Exception {
        mockMvc.perform(post("/book/toggleReplyLike").param("replyId", "9"))
            .andExpect(status().isOk()).andExpect(jsonPath("$.code").value(1001));
        verifyNoInteractions(likeService);
    }
}
