package com.java2nb.novel.controller;

import com.java2nb.novel.core.bean.UserDetails;
import com.java2nb.novel.core.enums.ResponseStatus;
import com.java2nb.novel.core.utils.JwtTokenUtil;
import com.java2nb.novel.service.UserOrderService;
import io.github.xxyopen.model.page.PageBean;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.converter.json.MappingJackson2HttpMessageConverter;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.util.List;

import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * UserFinanceController 集成测试：充值记录与订阅明细的登录态校验、默认分页参数与结果包装。
 */
class UserFinanceControllerIntegrationTest {

    private UserOrderService userOrderService;
    private JwtTokenUtil jwtTokenUtil;
    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        userOrderService = mock(UserOrderService.class);
        jwtTokenUtil = mock(JwtTokenUtil.class);

        UserFinanceController controller = new UserFinanceController(userOrderService);
        controller.setJwtTokenUtil(jwtTokenUtil);

        mockMvc = MockMvcBuilders.standaloneSetup(controller)
            .setMessageConverters(new MappingJackson2HttpMessageConverter())
            .build();
    }

    private UserDetails login() {
        UserDetails d = new UserDetails();
        d.setId(5L);
        d.setUsername("tester");
        d.setNickName("书虫");
        when(jwtTokenUtil.getUserDetailsFromToken("tk")).thenReturn(d);
        return d;
    }

    @Test
    void 未登录查询充值记录返回未登录() throws Exception {
        mockMvc.perform(get("/user/finance/rechargeRecord"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.code").value(ResponseStatus.NO_LOGIN.getCode()));

        verifyNoInteractions(userOrderService);
    }

    @Test
    void 充值记录使用默认分页参数() throws Exception {
        login();
        when(userOrderService.listRechargeRecordByPage(5L, 1, 10))
            .thenReturn(new PageBean<>(1, 10, 0, List.of()));

        mockMvc.perform(get("/user/finance/rechargeRecord").header("Authorization", "tk"))
            .andExpect(jsonPath("$.code").value(200));

        verify(userOrderService).listRechargeRecordByPage(5L, 1, 10);
    }

    @Test
    void 充值记录传入自定义分页参数() throws Exception {
        login();
        when(userOrderService.listRechargeRecordByPage(5L, 3, 20))
            .thenReturn(new PageBean<>(3, 20, 0, List.of()));

        mockMvc.perform(get("/user/finance/rechargeRecord").param("curr", "3").param("limit", "20")
                .header("Authorization", "tk"))
            .andExpect(jsonPath("$.code").value(200));

        verify(userOrderService).listRechargeRecordByPage(5L, 3, 20);
    }

    @Test
    void 未登录查询订阅明细返回未登录() throws Exception {
        mockMvc.perform(get("/user/finance/subscribeDetail"))
            .andExpect(jsonPath("$.code").value(ResponseStatus.NO_LOGIN.getCode()));

        verifyNoInteractions(userOrderService);
    }

    @Test
    void 订阅明细使用默认分页参数() throws Exception {
        login();
        when(userOrderService.listSubscribeDetailByPage(5L, 1, 10))
            .thenReturn(new PageBean<>(1, 10, 0, List.of()));

        mockMvc.perform(get("/user/finance/subscribeDetail").header("Authorization", "tk"))
            .andExpect(jsonPath("$.code").value(200));

        verify(userOrderService).listSubscribeDetailByPage(5L, 1, 10);
    }
}
