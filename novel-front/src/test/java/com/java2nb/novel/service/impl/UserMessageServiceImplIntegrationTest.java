package com.java2nb.novel.service.impl;

import com.java2nb.novel.entity.UserMessage;
import com.java2nb.novel.mapper.FrontUserMessageMapper;
import com.java2nb.novel.vo.UserMessageVO;
import io.github.xxyopen.model.page.PageBean;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

/**
 * UserMessageServiceImpl 集成测试：验证消息发送的过滤规则、内容摘要截断与各 Mapper 协作。
 */
class UserMessageServiceImplIntegrationTest {

    private FrontUserMessageMapper mapper;
    private UserMessageServiceImpl service;

    @BeforeEach
    void setUp() {
        mapper = mock(FrontUserMessageMapper.class);
        service = new UserMessageServiceImpl(mapper);
    }

    @AfterEach
    void tearDown() {
        com.github.pagehelper.PageHelper.clearPage();
    }

    @Test
    void 正常发送回复消息并落库字段正确() {
        service.sendReplyMessage(1L, 2L, UserMessage.TYPE_PARAGRAPH_REPLY, 100L, 200L, 300L, "  很棒\n的回复  ");

        ArgumentCaptor<UserMessage> captor = ArgumentCaptor.forClass(UserMessage.class);
        verify(mapper).insert(captor.capture());
        UserMessage msg = captor.getValue();
        assertEquals(2L, msg.getUserId());
        assertEquals(1L, msg.getSendUserId());
        assertEquals(UserMessage.TYPE_PARAGRAPH_REPLY, msg.getMsgType());
        assertEquals(100L, msg.getBookId());
        assertEquals(200L, msg.getBookIndexId());
        assertEquals(300L, msg.getTargetId());
        assertEquals("很棒 的回复", msg.getContent());
        assertEquals((byte) 0, msg.getReadFlag());
    }

    @Test
    void 内容摘要超过200字符时截断() {
        String longContent = "a".repeat(250);
        service.sendReplyMessage(1L, 2L, UserMessage.TYPE_BOOK_COMMENT_REPLY, 100L, null, 300L, longContent);

        ArgumentCaptor<UserMessage> captor = ArgumentCaptor.forClass(UserMessage.class);
        verify(mapper).insert(captor.capture());
        assertEquals(200, captor.getValue().getContent().length());
    }

    @Test
    void 接收人为空时不发送() {
        service.sendReplyMessage(1L, null, UserMessage.TYPE_PARAGRAPH_REPLY, 100L, 200L, 300L, "内容");
        verify(mapper, never()).insert(any());
    }

    @Test
    void 自己回复自己时不发送() {
        service.sendReplyMessage(1L, 1L, UserMessage.TYPE_PARAGRAPH_REPLY, 100L, 200L, 300L, "内容");
        verify(mapper, never()).insert(any());
    }

    @Test
    void 目标评论为空时不发送() {
        service.sendReplyMessage(1L, 2L, UserMessage.TYPE_PARAGRAPH_REPLY, 100L, 200L, null, "内容");
        verify(mapper, never()).insert(any());
    }

    @Test
    void 空白内容时摘要为null仍落库() {
        service.sendReplyMessage(1L, 2L, UserMessage.TYPE_PARAGRAPH_REPLY, 100L, 200L, 300L, "  \n\t ");
        ArgumentCaptor<UserMessage> captor = ArgumentCaptor.forClass(UserMessage.class);
        verify(mapper).insert(captor.capture());
        assertNull(captor.getValue().getContent());
    }

    @Test
    void 分页查询消息列表返回Mapper数据() {
        when(mapper.listByPage(5L, (byte) 2)).thenReturn(List.of(new UserMessageVO()));

        PageBean<UserMessageVO> page = service.listMyMessageByPage(5L, (byte) 2, 1, 10);

        assertNotNull(page);
        assertEquals(1, page.getList().size());
        verify(mapper).listByPage(5L, (byte) 2);
    }

    @Test
    void 统计未读数委托Mapper() {
        when(mapper.countUnread(7L, null)).thenReturn(9L);
        assertEquals(9L, service.countUnread(7L, null));
        verify(mapper).countUnread(7L, null);
    }

    @Test
    void 标记已读委托Mapper() {
        service.markRead(7L, 88L);
        verify(mapper).markRead(7L, 88L);
    }

    @Test
    void 全部标记已读委托Mapper() {
        service.markAllRead(7L, (byte) 1);
        verify(mapper).markAllRead(7L, (byte) 1);
    }
}
