package com.java2nb.novel.controller;

import com.java2nb.novel.service.OrderService;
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
 * OrderController 集成测试：支付订单列表筛选、详情、单条/批量删除的参数绑定与委托。
 */
class OrderControllerIntegrationTest {

    private OrderService orderService;
    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        orderService = mock(OrderService.class);
        mockMvc = MockMvcBuilders.standaloneSetup(new OrderController(orderService))
            .setMessageConverters(new MappingJackson2HttpMessageConverter())
            .build();
    }

    @Test
    void 订单列表使用默认分页与空筛选条件() throws Exception {
        when(orderService.payList(null, null, 1, 10)).thenReturn(new PageBean<>(1, 10, 0, List.of()));

        mockMvc.perform(get("/order/pay/list"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.code").value(200));

        verify(orderService).payList(null, null, 1, 10);
    }

    @Test
    void 订单列表传递关键字与用户筛选() throws Exception {
        when(orderService.payList("T1", 5L, 2, 20)).thenReturn(new PageBean<>(2, 20, 0, List.of()));

        mockMvc.perform(get("/order/pay/list").param("keyword", "T1").param("userId", "5")
                .param("curr", "2").param("limit", "20"))
            .andExpect(jsonPath("$.code").value(200));

        verify(orderService).payList("T1", 5L, 2, 20);
    }

    @Test
    void 订单详情按ID查询() throws Exception {
        mockMvc.perform(get("/order/pay/get").param("id", "9"))
            .andExpect(jsonPath("$.code").value(200));

        verify(orderService).payGet(9L);
    }

    @Test
    void 删除订单按ID委托() throws Exception {
        mockMvc.perform(post("/order/pay/remove").param("id", "9"))
            .andExpect(jsonPath("$.code").value(200));

        verify(orderService).payRemove(9L);
    }

    @Test
    void 批量删除订单传递ID串() throws Exception {
        mockMvc.perform(post("/order/pay/batchRemove").param("ids", "1,2,3"))
            .andExpect(jsonPath("$.code").value(200));

        verify(orderService).payBatchRemove("1,2,3");
    }

    @Test
    void 缺少必填参数返回400() throws Exception {
        mockMvc.perform(get("/order/pay/get"))
            .andExpect(status().isBadRequest());

        verifyNoInteractions(orderService);
    }
}
