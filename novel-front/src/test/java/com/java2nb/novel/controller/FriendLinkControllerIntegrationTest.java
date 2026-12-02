package com.java2nb.novel.controller;

import com.java2nb.novel.entity.FriendLink;
import com.java2nb.novel.service.FriendLinkService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.converter.json.MappingJackson2HttpMessageConverter;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.util.List;

import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/**
 * FriendLinkController 集成测试：MockMvc standalone 验证路由、Service 调用与 RestResult 包装。
 * 不加载 Spring 上下文，避免全局 Filter / AI / DB 依赖。
 */
class FriendLinkControllerIntegrationTest {

    private FriendLinkService service;
    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        service = mock(FriendLinkService.class);
        mockMvc = MockMvcBuilders.standaloneSetup(new FriendLinkController(service))
            .setMessageConverters(new MappingJackson2HttpMessageConverter())
            .build();
    }

    @Test
    void listIndexLink_shouldReturnOkWithLinks() throws Exception {
        FriendLink link = new FriendLink();
        link.setId(1);
        link.setLinkName("开源中国");
        link.setLinkUrl("https://oschina.net");
        when(service.listIndexLink()).thenReturn(List.of(link));

        mockMvc.perform(get("/friendLink/listIndexLink"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.code").value(200))
            .andExpect(jsonPath("$.data.length()").value(1))
            .andExpect(jsonPath("$.data[0].linkName").value("开源中国"))
            .andExpect(jsonPath("$.data[0].linkUrl").value("https://oschina.net"));
        verify(service).listIndexLink();
    }

    @Test
    void listIndexLink_shouldReturnEmptyListWhenNoLinks() throws Exception {
        when(service.listIndexLink()).thenReturn(List.of());
        mockMvc.perform(get("/friendLink/listIndexLink"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.code").value(200))
            .andExpect(jsonPath("$.data.length()").value(0));
    }

    @Test
    void listIndexLink_shouldPropagateServiceException() {
        // Service 异常不被 Controller 吞掉（由全局异常处理器统一处理）
        FriendLinkController controller = new FriendLinkController(service);
        when(service.listIndexLink()).thenThrow(new RuntimeException("db down"));
        org.junit.jupiter.api.Assertions.assertThrows(RuntimeException.class,
            controller::listIndexLink);
    }

    @Test
    void wrongHttpMethod_shouldReturn405() throws Exception {
        mockMvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post("/friendLink/listIndexLink"))
            .andExpect(status().isMethodNotAllowed());
        verifyNoInteractions(service);
    }
}
