package com.java2nb.novel.controller;

import com.java2nb.novel.core.bean.UserDetails;
import com.java2nb.novel.core.utils.JwtTokenUtil;
import com.java2nb.novel.service.UserMessageService;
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
 * MessageController 集成测试：4 个消息端点的分页/类型参数绑定与未登录错误码。
 */
class MessageControllerIntegrationTest {

    private static final String TOKEN = "test-token";
    private static final Long USER_ID = 1001L;

    private UserMessageService service;
    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        service = mock(UserMessageService.class);
        JwtTokenUtil jwtTokenUtil = mock(JwtTokenUtil.class);
        UserDetails user = new UserDetails();
        user.setId(USER_ID);
        when(jwtTokenUtil.getUserDetailsFromToken(TOKEN)).thenReturn(user);

        MessageController controller = new MessageController(service);
        controller.setJwtTokenUtil(jwtTokenUtil);
        mockMvc = MockMvcBuilders.standaloneSetup(controller)
            .setMessageConverters(new MappingJackson2HttpMessageConverter())
            .build();
    }

    @Test
    void 消息分页_未登录返回未登录错误码() throws Exception {
        mockMvc.perform(get("/user/message/listByPage"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.code").value(1001));
        verifyNoInteractions(service);
    }

    @Test
    void 消息分页_默认分页参数且msgType为空() throws Exception {
        when(service.listMyMessageByPage(USER_ID, null, 1, 10))
            .thenReturn(new PageBean<>(1, 10, 0, List.of()));
        mockMvc.perform(get("/user/message/listByPage").header("Authorization", TOKEN))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.code").value(200));
        verify(service).listMyMessageByPage(USER_ID, null, 1, 10);
    }

    @Test
    void 消息分页_显式msgType与分页参数() throws Exception {
        when(service.listMyMessageByPage(USER_ID, (byte) 2, 2, 5))
            .thenReturn(new PageBean<>(2, 5, 0, List.of()));
        mockMvc.perform(get("/user/message/listByPage")
                .header("Authorization", TOKEN)
                .param("msgType", "2").param("curr", "2").param("limit", "5"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.code").value(200));
        verify(service).listMyMessageByPage(USER_ID, (byte) 2, 2, 5);
    }

    @Test
    void 未读数_未登录返回错误码_已登录返回数量() throws Exception {
        mockMvc.perform(get("/user/message/unreadCount"))
            .andExpect(status().isOk()).andExpect(jsonPath("$.code").value(1001));
        when(service.countUnread(USER_ID, null)).thenReturn(3L);
        mockMvc.perform(get("/user/message/unreadCount").header("Authorization", TOKEN))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.code").value(200))
            .andExpect(jsonPath("$.data").value(3));
        verify(service).countUnread(USER_ID, null);
    }

    @Test
    void 未读数_按消息类型过滤() throws Exception {
        when(service.countUnread(USER_ID, (byte) 1)).thenReturn(1L);
        mockMvc.perform(get("/user/message/unreadCount")
                .header("Authorization", TOKEN).param("msgType", "1"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.data").value(1));
        verify(service).countUnread(USER_ID, (byte) 1);
    }

    @Test
    void 单条标记已读_未登录与正常路径() throws Exception {
        mockMvc.perform(post("/user/message/read").param("messageId", "7"))
            .andExpect(status().isOk()).andExpect(jsonPath("$.code").value(1001));
        mockMvc.perform(post("/user/message/read")
                .header("Authorization", TOKEN).param("messageId", "7"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.code").value(200));
        verify(service).markRead(USER_ID, 7L);
    }

    @Test
    void 单条标记已读_缺少messageId返回400() throws Exception {
        mockMvc.perform(post("/user/message/read").header("Authorization", TOKEN))
            .andExpect(status().isBadRequest());
        verifyNoInteractions(service);
    }

    @Test
    void 全部标记已读_未登录与正常路径() throws Exception {
        mockMvc.perform(post("/user/message/readAll"))
            .andExpect(status().isOk()).andExpect(jsonPath("$.code").value(1001));
        mockMvc.perform(post("/user/message/readAll").header("Authorization", TOKEN))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.code").value(200));
        verify(service).markAllRead(USER_ID, null);
    }

    @Test
    void 全部标记已读_按类型过滤() throws Exception {
        mockMvc.perform(post("/user/message/readAll")
                .header("Authorization", TOKEN).param("msgType", "3"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.code").value(200));
        verify(service).markAllRead(USER_ID, (byte) 3);
    }
}
