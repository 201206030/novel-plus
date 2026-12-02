package com.java2nb.novel.service.impl;

import com.java2nb.novel.entity.BookParagraphComment;
import com.java2nb.novel.entity.UserMessage;
import com.java2nb.novel.mapper.FrontBookParagraphCommentMapper;
import com.java2nb.novel.service.LikeService;
import com.java2nb.novel.service.UserMessageService;
import com.java2nb.novel.vo.BookParagraphCommentVO;
import io.github.xxyopen.web.exception.BusinessException;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

/**
 * BookParagraphCommentServiceImpl 集成测试：验证段落评论计数、两级树组装、顶层/回复落库规则与消息通知。
 */
class BookParagraphCommentServiceImplIntegrationTest {

    private FrontBookParagraphCommentMapper mapper;
    private UserMessageService userMessageService;
    private LikeService likeService;
    private BookParagraphCommentServiceImpl service;

    @BeforeEach
    void setUp() {
        mapper = mock(FrontBookParagraphCommentMapper.class);
        userMessageService = mock(UserMessageService.class);
        likeService = mock(LikeService.class);
        service = new BookParagraphCommentServiceImpl(mapper, userMessageService, likeService);
    }

    @AfterEach
    void tearDown() {
        com.github.pagehelper.PageHelper.clearPage();
    }

    private BookParagraphComment comment(Long rootId) {
        BookParagraphComment c = new BookParagraphComment();
        c.setBookId(100L);
        c.setBookIndexId(200L);
        c.setParagraphIdx(3);
        c.setRootId(rootId);
        c.setCommentContent("评论内容");
        return c;
    }

    @Test
    void 统计段落评论数目录ID为空时返回空Map() {
        assertTrue(service.listParagraphCommentCounts(null).isEmpty());
        verifyNoInteractions(mapper);
    }

    @Test
    void 统计段落评论数按数字字段转换() {
        Map<String, Object> row1 = new HashMap<>();
        row1.put("idx", 2);
        row1.put("num", 5L);
        Map<String, Object> row2 = new HashMap<>();
        row2.put("idx", 4);
        row2.put("num", 3);
        when(mapper.countGroupByParagraph(200L)).thenReturn(List.of(row1, row2));

        Map<Integer, Integer> result = service.listParagraphCommentCounts(200L);

        assertEquals(2, result.size());
        assertEquals(5, result.get(2));
        assertEquals(3, result.get(4));
        verify(mapper).countGroupByParagraph(200L);
    }

    @Test
    void 统计段落评论数忽略空字段行() {
        Map<String, Object> row = new HashMap<>();
        row.put("idx", null);
        row.put("num", 9);
        when(mapper.countGroupByParagraph(200L)).thenReturn(List.of(row));

        assertTrue(service.listParagraphCommentCounts(200L).isEmpty());
    }

    @Test
    void 查询段落评论参数非法时抛异常() {
        assertThrows(BusinessException.class, () -> service.listParagraphComment(null, 1));
        assertThrows(BusinessException.class, () -> service.listParagraphComment(200L, -1));
        verifyNoInteractions(mapper);
    }

    @Test
    void 查询段落评论组装两级树顶层倒序并补充回复() {
        BookParagraphCommentVO top1 = new BookParagraphCommentVO();
        top1.setId(1L);
        top1.setRootId(0L);
        BookParagraphCommentVO top2 = new BookParagraphCommentVO();
        top2.setId(2L);
        top2.setRootId(0L);
        BookParagraphCommentVO reply = new BookParagraphCommentVO();
        reply.setId(3L);
        reply.setRootId(1L);
        when(mapper.listByParagraph(200L, 3)).thenReturn(List.of(top1, top2, reply));
        when(likeService.getCommentLikesCount(2L)).thenReturn(5L);
        when(likeService.getCommentUnLikesCount(2L)).thenReturn(1L);
        when(likeService.getCommentLikesCount(1L)).thenReturn(0L);
        when(likeService.getCommentUnLikesCount(1L)).thenReturn(0L);
        when(likeService.getCommentLikesCount(3L)).thenReturn(7L);
        when(likeService.getCommentUnLikesCount(3L)).thenReturn(2L);

        List<BookParagraphCommentVO> result = service.listParagraphComment(200L, 3);

        assertEquals(2, result.size());
        assertEquals(2L, result.get(0).getId());
        assertEquals(1L, result.get(1).getId());
        assertEquals(1, result.get(1).getReplies().size());
        assertEquals(1, result.get(1).getReplyCount());
        assertTrue(result.get(0).getReplies().isEmpty());
        // 点赞数只在 Redis 里，SQL 查不到，必须由服务层补齐，否则刷新后归零
        assertEquals(5L, result.get(0).getLikesCount());
        assertEquals(1L, result.get(0).getUnLikesCount());
        assertEquals(0L, result.get(1).getLikesCount());
        assertEquals(7L, result.get(1).getReplies().get(0).getLikesCount());
        assertEquals(2L, result.get(1).getReplies().get(0).getUnLikesCount());
    }

    @Test
    void 新增顶层段评设置根标识与回复数() {
        service.addParagraphComment(7L, comment(0L));

        ArgumentCaptor<BookParagraphComment> captor = ArgumentCaptor.forClass(BookParagraphComment.class);
        verify(mapper).insert(captor.capture());
        assertEquals(0L, captor.getValue().getRootId());
        assertEquals(0, captor.getValue().getReplyCount());
        assertNull(captor.getValue().getReplyUserName());
        assertEquals(7L, captor.getValue().getCreateUserId());
        assertNotNull(captor.getValue().getCreateTime());
        verify(mapper, never()).addReplyCount(anyLong());
        verifyNoInteractions(userMessageService);
    }

    @Test
    void 新增顶层段评生成雪花ID() {
        service.addParagraphComment(7L, comment(0L));

        ArgumentCaptor<BookParagraphComment> captor = ArgumentCaptor.forClass(BookParagraphComment.class);
        verify(mapper).insert(captor.capture());
        // 不再依赖数据库自增：分库分表后自增ID会冲突，且会与书评ID重叠导致Redis点赞数据串号
        assertNotNull(captor.getValue().getId());
        assertTrue(captor.getValue().getId() > 0);
    }

    @Test
    void 新增段评参数非法时抛异常() {
        BookParagraphComment bad = comment(0L);
        bad.setBookId(null);
        assertThrows(BusinessException.class, () -> service.addParagraphComment(7L, bad));
        verifyNoInteractions(mapper);
    }

    @Test
    void 新增段评内容超长时抛异常() {
        BookParagraphComment bad = comment(0L);
        bad.setCommentContent("a".repeat(201));
        assertThrows(BusinessException.class, () -> service.addParagraphComment(7L, bad));
        verifyNoInteractions(mapper);
    }

    @Test
    void 回复段评根评论不存在时抛异常() {
        when(mapper.getById(9L)).thenReturn(null);

        assertThrows(BusinessException.class, () -> service.addParagraphComment(7L, comment(9L)));
        verify(mapper, never()).insert(any());
    }

    @Test
    void 回复段评坐标不一致时抛异常() {
        BookParagraphCommentVO root = new BookParagraphCommentVO();
        root.setId(9L);
        root.setRootId(0L);
        root.setBookId(100L);
        root.setBookIndexId(999L);
        root.setParagraphIdx(3);
        when(mapper.getById(9L)).thenReturn(root);

        assertThrows(BusinessException.class, () -> service.addParagraphComment(7L, comment(9L)));
        verify(mapper, never()).insert(any());
    }

    @Test
    void 回复段评成功时以根坐标落库并通知被回复人() {
        BookParagraphCommentVO root = new BookParagraphCommentVO();
        root.setId(9L);
        root.setRootId(0L);
        root.setBookId(100L);
        root.setBookIndexId(200L);
        root.setParagraphIdx(3);
        root.setCreateUserId(8L);
        when(mapper.getById(9L)).thenReturn(root);

        BookParagraphComment reply = comment(9L);
        reply.setReplyUserId(6L);
        reply.setReplyUserName("张三");
        service.addParagraphComment(7L, reply);

        ArgumentCaptor<BookParagraphComment> captor = ArgumentCaptor.forClass(BookParagraphComment.class);
        verify(mapper).insert(captor.capture());
        assertEquals(100L, captor.getValue().getBookId());
        assertEquals(3, captor.getValue().getParagraphIdx());
        assertEquals("张三", captor.getValue().getReplyUserName());
        // 回复同样使用雪花ID，且不会与根评论ID相同
        assertNotNull(captor.getValue().getId());
        assertNotEquals(9L, captor.getValue().getId());
        verify(mapper).addReplyCount(9L);
        verify(userMessageService).sendReplyMessage(7L, 6L, UserMessage.TYPE_PARAGRAPH_REPLY,
            100L, 200L, 9L, "评论内容");
    }

    @Test
    void 回复人名称超50字符时截断() {
        BookParagraphCommentVO root = new BookParagraphCommentVO();
        root.setId(9L);
        root.setRootId(0L);
        root.setBookId(100L);
        root.setBookIndexId(200L);
        root.setParagraphIdx(3);
        when(mapper.getById(9L)).thenReturn(root);

        BookParagraphComment reply = comment(9L);
        reply.setReplyUserName("a".repeat(60));
        service.addParagraphComment(7L, reply);

        ArgumentCaptor<BookParagraphComment> captor = ArgumentCaptor.forClass(BookParagraphComment.class);
        verify(mapper).insert(captor.capture());
        assertEquals(50, captor.getValue().getReplyUserName().length());
    }

    @Test
    void 我的段评分页返回Mapper数据() {
        BookParagraphCommentVO mine = new BookParagraphCommentVO();
        mine.setId(11L);
        when(mapper.listMyParagraphComment(7L)).thenReturn(List.of(mine));
        when(likeService.getCommentLikesCount(11L)).thenReturn(3L);
        when(likeService.getCommentUnLikesCount(11L)).thenReturn(4L);

        var page = service.listMyParagraphCommentByPage(7L, 1, 10);

        assertNotNull(page);
        assertEquals(1, page.getList().size());
        assertEquals(3L, page.getList().get(0).getLikesCount());
        assertEquals(4L, page.getList().get(0).getUnLikesCount());
        verify(mapper).listMyParagraphComment(7L);
    }
}
