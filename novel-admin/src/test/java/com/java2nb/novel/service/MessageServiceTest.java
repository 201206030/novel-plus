package com.java2nb.novel.service;

import com.java2nb.novel.entity.UserMessage;
import com.java2nb.novel.mapper.AdminUserMessageMapper;
import com.java2nb.novel.vo.AdminUserMessageVO;
import io.github.xxyopen.web.exception.BusinessException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

/**
 * MessageService 单元测试：消息查询、发送默认值填充与删除入口拦截。
 */
class MessageServiceTest {

    private AdminUserMessageMapper mapper;
    private MessageService service;

    @BeforeEach
    void setUp() {
        mapper = mock(AdminUserMessageMapper.class);
        service = new MessageService(mapper);
    }

    @Test
    void 消息列表应包装结果并传入全部过滤条件() {
        when(mapper.listAll(5L, (byte) 1, (byte) 0)).thenReturn(List.of(new AdminUserMessageVO()));
        assertNotNull(service.list(5L, (byte) 1, (byte) 0, 2, 20));
        verify(mapper).listAll(5L, (byte) 1, (byte) 0);
    }

    @Test
    void 消息详情不存在应抛业务异常() {
        when(mapper.getById(1L)).thenReturn(null);
        BusinessException ex = assertThrows(BusinessException.class, () -> service.get(1L));
        assertEquals("消息不存在", ex.getResultCode().getMsg());
    }

    @Test
    void 发送消息应填充系统通知默认字段并落库() {
        UserMessage message = new UserMessage();
        message.setUserId(9L);
        message.setContent("结算通知");

        service.send(message);

        ArgumentCaptor<UserMessage> captor = ArgumentCaptor.forClass(UserMessage.class);
        verify(mapper).insert(captor.capture());
        UserMessage saved = captor.getValue();
        assertSame(message, saved);
        assertEquals((byte) UserMessage.TYPE_SYSTEM_NOTICE, saved.getMsgType());
        assertEquals(1L, saved.getSendUserId());
        assertEquals(0L, saved.getTargetId());
        assertEquals((byte) 0, saved.getReadFlag());
        assertNotNull(saved.getCreateTime());
    }

    @Test
    void 发送时保留传入的发送人与关联ID() {
        UserMessage message = new UserMessage();
        message.setUserId(9L);
        message.setContent("评论回复");
        message.setSendUserId(3L);
        message.setTargetId(88L);
        service.send(message);
        assertEquals(3L, message.getSendUserId());
        assertEquals(88L, message.getTargetId());
    }

    @Test
    void 未选用户或内容为空应拒绝发送() {
        UserMessage noUser = new UserMessage();
        noUser.setContent("内容");
        assertEquals("请选择接收用户", assertThrows(BusinessException.class,
                () -> service.send(noUser)).getResultCode().getMsg());

        UserMessage noContent = new UserMessage();
        noContent.setUserId(1L);
        assertEquals("消息内容不能为空", assertThrows(BusinessException.class,
                () -> service.send(noContent)).getResultCode().getMsg());
        verifyNoInteractions(mapper);
    }

    @Test
    void 单条与批量删除均应被拒绝() {
        assertEquals("消息不支持删除，如需清理请联系用户前台删除", assertThrows(BusinessException.class,
                () -> service.remove(1L)).getResultCode().getMsg());
        assertEquals("消息不支持删除，如需清理请联系用户前台删除", assertThrows(BusinessException.class,
                () -> service.batchRemove("1,2")).getResultCode().getMsg());
    }
}
