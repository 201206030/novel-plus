package com.java2nb.novel.service.impl;

import com.java2nb.novel.entity.Book;
import com.java2nb.novel.entity.BookComment;
import com.java2nb.novel.entity.BookCommentReply;
import com.java2nb.novel.entity.BookParagraphComment;
import com.java2nb.novel.mapper.FrontBookMapper;
import com.java2nb.novel.mapper.FrontBookParagraphCommentMapper;
import com.java2nb.novel.service.BookParagraphCommentService;
import com.java2nb.novel.service.BookService;
import com.java2nb.novel.vo.BookParagraphCommentVO;
import io.github.xxyopen.web.exception.BusinessException;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

/**
 * AuthorCommentServiceImpl 集成测试：验证作品归属校验、书评/段评回复协作与内容长度校验。
 */
class AuthorCommentServiceImplIntegrationTest {

    private FrontBookMapper bookMapper;
    private FrontBookParagraphCommentMapper paragraphCommentMapper;
    private BookService bookService;
    private BookParagraphCommentService paragraphCommentService;
    private AuthorCommentServiceImpl service;

    @BeforeEach
    void setUp() {
        bookMapper = mock(FrontBookMapper.class);
        paragraphCommentMapper = mock(FrontBookParagraphCommentMapper.class);
        bookService = mock(BookService.class);
        paragraphCommentService = mock(BookParagraphCommentService.class);
        service = new AuthorCommentServiceImpl(bookMapper, paragraphCommentMapper, bookService, paragraphCommentService);
    }

    @AfterEach
    void tearDown() {
        com.github.pagehelper.PageHelper.clearPage();
    }

    private Book ownedBook() {
        Book book = new Book();
        book.setId(100L);
        book.setAuthorId(5L);
        return book;
    }

    private void stubOwnedBook() {
        when(bookMapper.selectMany(any())).thenReturn(List.of(ownedBook()));
    }

    @Test
    void 查询我的作品委托Mapper() {
        when(bookMapper.selectMany(any())).thenReturn(List.of(ownedBook()));

        List<Book> result = service.listMyBooks(5L);

        assertEquals(1, result.size());
        verify(bookMapper).selectMany(any());
    }

    @Test
    void 校验作品归属命中时返回书籍() {
        stubOwnedBook();

        Book result = service.checkBookOwned(100L, 5L);

        assertEquals(100L, result.getId());
    }

    @Test
    void 校验作品归属未命中时抛出业务异常() {
        when(bookMapper.selectMany(any())).thenReturn(List.of());

        assertThrows(BusinessException.class, () -> service.checkBookOwned(100L, 5L));
    }

    @Test
    void 查询书评回复评论不存在时抛异常() {
        when(bookService.getBookComment(9L)).thenReturn(null);

        assertThrows(BusinessException.class, () -> service.listBookReplies(5L, 9L, 1, 10));
        verifyNoInteractions(bookMapper);
    }

    @Test
    void 查询书评回复正常委托BookService分页() {
        BookComment comment = new BookComment();
        comment.setId(9L);
        comment.setBookId(100L);
        when(bookService.getBookComment(9L)).thenReturn(comment);
        stubOwnedBook();

        service.listBookReplies(5L, 9L, 2, 20);

        verify(bookMapper).selectMany(any());
        verify(bookService).listCommentReplyByPage(null, 9L, 2, 20);
    }

    @Test
    void 查询书评列表正常委托BookService分页() {
        stubOwnedBook();

        service.listBookComments(5L, 100L, 1, 10);

        verify(bookMapper).selectMany(any());
        verify(bookService).listCommentByPage(null, 100L, 1, 10);
    }

    @Test
    void 查询段评列表按顶层评论分组回复() {
        stubOwnedBook();
        BookParagraphCommentVO top = new BookParagraphCommentVO();
        top.setId(1L);
        top.setRootId(0L);
        BookParagraphCommentVO reply = new BookParagraphCommentVO();
        reply.setId(2L);
        reply.setRootId(1L);
        when(paragraphCommentMapper.listTopByBook(100L)).thenReturn(List.of(top));
        when(paragraphCommentMapper.listRepliesByRootIds(anyList())).thenReturn(List.of(reply));

        var page = service.listParagraphComments(5L, 100L, 1, 10);

        assertNotNull(page);
        assertEquals(1, page.getList().size());
        assertEquals(1, page.getList().get(0).getReplies().size());
        assertEquals(2L, page.getList().get(0).getReplies().get(0).getId());
        verify(paragraphCommentMapper).listRepliesByRootIds(List.of(1L));
    }

    @Test
    void 查询段评列表顶层为空时不查回复() {
        stubOwnedBook();
        when(paragraphCommentMapper.listTopByBook(100L)).thenReturn(List.of());

        var page = service.listParagraphComments(5L, 100L, 1, 10);

        assertTrue(page.getList().isEmpty());
        verify(paragraphCommentMapper, never()).listRepliesByRootIds(anyList());
    }

    @Test
    void 回复书评评论不存在时抛异常() {
        when(bookService.getBookComment(9L)).thenReturn(null);

        assertThrows(BusinessException.class, () -> service.replyBookComment(1L, 5L, 9L, "内容"));
        verify(bookService, never()).addBookCommentReply(anyLong(), any());
    }

    @Test
    void 回复书评成功时内容去空格并落库() {
        BookComment comment = new BookComment();
        comment.setId(9L);
        comment.setBookId(100L);
        when(bookService.getBookComment(9L)).thenReturn(comment);
        stubOwnedBook();

        service.replyBookComment(1L, 5L, 9L, "  好文  ");

        ArgumentCaptor<BookCommentReply> captor = ArgumentCaptor.forClass(BookCommentReply.class);
        verify(bookService).addBookCommentReply(eq(1L), captor.capture());
        assertEquals(9L, captor.getValue().getCommentId());
        assertEquals("好文", captor.getValue().getReplyContent());
    }

    @Test
    void 回复书评内容超长时抛异常不落库() {
        BookComment comment = new BookComment();
        comment.setId(9L);
        comment.setBookId(100L);
        when(bookService.getBookComment(9L)).thenReturn(comment);
        stubOwnedBook();

        assertThrows(BusinessException.class,
            () -> service.replyBookComment(1L, 5L, 9L, "a".repeat(201)));
        verify(bookService, never()).addBookCommentReply(anyLong(), any());
    }

    @Test
    void 回复段评根评论不存在时抛异常() {
        when(paragraphCommentMapper.getById(9L)).thenReturn(null);

        assertThrows(BusinessException.class,
            () -> service.replyParagraphComment(1L, 5L, 9L, "内容", 2L, "张三"));
        verifyNoInteractions(bookMapper);
    }

    @Test
    void 回复段评成功时坐标以根评论为准() {
        BookParagraphCommentVO root = new BookParagraphCommentVO();
        root.setId(9L);
        root.setRootId(0L);
        root.setBookId(100L);
        root.setBookIndexId(200L);
        root.setParagraphIdx(3);
        when(paragraphCommentMapper.getById(9L)).thenReturn(root);
        stubOwnedBook();

        service.replyParagraphComment(1L, 5L, 9L, " 精彩 ", 2L, "张三");

        ArgumentCaptor<BookParagraphComment> captor = ArgumentCaptor.forClass(BookParagraphComment.class);
        verify(paragraphCommentService).addParagraphComment(eq(1L), captor.capture());
        assertEquals(100L, captor.getValue().getBookId());
        assertEquals(200L, captor.getValue().getBookIndexId());
        assertEquals(3, captor.getValue().getParagraphIdx());
        assertEquals(9L, captor.getValue().getRootId());
        assertEquals("精彩", captor.getValue().getCommentContent());
    }

    @Test
    void 回复段评内容为空时抛异常() {
        BookParagraphCommentVO root = new BookParagraphCommentVO();
        root.setId(9L);
        root.setRootId(0L);
        root.setBookId(100L);
        when(paragraphCommentMapper.getById(9L)).thenReturn(root);
        stubOwnedBook();

        assertThrows(BusinessException.class,
            () -> service.replyParagraphComment(1L, 5L, 9L, "  ", 2L, "张三"));
        verifyNoInteractions(paragraphCommentService);
    }
}
