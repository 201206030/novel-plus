package com.java2nb.novel.controller;

import com.java2nb.novel.service.MessageService;
import io.github.xxyopen.model.page.PageBean;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.converter.json.MappingJackson2HttpMessageConverter;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.util.List;

import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/**
 * MessageController 集成测试：站内信列表筛选、详情、发送与删除。
 */
class MessageControllerIntegrationTest {

    private MessageService messageService;
    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        messageService = mock(MessageService.class);
        mockMvc = MockMvcBuilders.standaloneSetup(new MessageController(messageService))
            .setMessageConverters(new MappingJackson2HttpMessageConverter())
            .build();
    }

    @Test
    void 消息列表使用默认分页() throws Exception {
        when(messageService.list(null, null, null, 1, 10)).thenReturn(new PageBean<>(1, 10, 0, List.of()));

        mockMvc.perform(get("/message/userMessage/list"))
            .andExpect(jsonPath("$.code").value(200));

        verify(messageService).list(null, null, null, 1, 10);
    }

    @Test
    void 消息列表传递用户与类型筛选() throws Exception {
        when(messageService.list(5L, (byte) 1, (byte) 0, 1, 10))
            .thenReturn(new PageBean<>(1, 10, 0, List.of()));

        mockMvc.perform(get("/message/userMessage/list").param("userId", "5").param("msgType", "1")
                .param("readFlag", "0"))
            .andExpect(jsonPath("$.code").value(200));

        verify(messageService).list(5L, (byte) 1, (byte) 0, 1, 10);
    }

    @Test
    void 消息详情按ID查询() throws Exception {
        mockMvc.perform(get("/message/userMessage/get").param("id", "9"))
            .andExpect(jsonPath("$.code").value(200));

        verify(messageService).get(9L);
    }

    @Test
    void 发送消息绑定表单字段() throws Exception {
        mockMvc.perform(post("/message/userMessage/send").param("userId", "5").param("content", "公告"))
            .andExpect(jsonPath("$.code").value(200));

        verify(messageService).send(argThat(m -> m.getUserId() != null && m.getUserId() == 5L));
    }

    @Test
    void 删除消息按ID委托() throws Exception {
        mockMvc.perform(post("/message/userMessage/remove").param("id", "9"))
            .andExpect(jsonPath("$.code").value(200));

        verify(messageService).remove(9L);
    }

    @Test
    void 批量删除消息传递ID串() throws Exception {
        mockMvc.perform(post("/message/userMessage/batchRemove").param("ids", "1,2"))
            .andExpect(jsonPath("$.code").value(200));

        verify(messageService).batchRemove("1,2");
    }
}
