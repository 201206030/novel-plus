package com.java2nb.novel.service.impl;

import com.java2nb.novel.entity.OrderPay;
import com.java2nb.novel.mapper.OrderPayMapper;
import com.java2nb.novel.service.UserService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;
import org.mybatis.dynamic.sql.update.render.UpdateStatementProvider;
import org.mybatis.dynamic.sql.select.render.SelectStatementProvider;

/**
 * OrderServiceImpl 集成测试：验证支付订单创建字段、支付成功回调的余额入账与幂等/空数据行为。
 */
class OrderServiceImplIntegrationTest {

    private OrderPayMapper mapper;
    private UserService userService;
    private OrderServiceImpl service;

    @BeforeEach
    void setUp() {
        mapper = mock(OrderPayMapper.class);
        userService = mock(UserService.class);
        service = new OrderServiceImpl(mapper, userService);
    }

    private OrderPay pendingOrder() {
        OrderPay order = new OrderPay();
        order.setId(1L);
        order.setUserId(10L);
        order.setTotalAmount(2);
        order.setPayStatus((byte) 2);
        return order;
    }

    @Test
    void 创建支付订单落库并返回商户订单号() {
        Long outTradeNo = service.createPayOrder((byte) 1, 5, 10L);

        assertNotNull(outTradeNo);
        assertTrue(outTradeNo > 0);
        ArgumentCaptor<OrderPay> captor = ArgumentCaptor.forClass(OrderPay.class);
        verify(mapper).insertSelective(captor.capture());
        assertEquals(outTradeNo, captor.getValue().getOutTradeNo());
        assertEquals((byte) 1, captor.getValue().getPayChannel());
        assertEquals(5, captor.getValue().getTotalAmount());
        assertEquals(10L, captor.getValue().getUserId());
        assertNotNull(captor.getValue().getCreateTime());
        assertNotNull(captor.getValue().getUpdateTime());
    }

    @Test
    void 支付成功更新订单并增加用户余额() {
        when(mapper.selectOne(any(SelectStatementProvider.class))).thenReturn(Optional.of(pendingOrder()));
        when(mapper.update(any(UpdateStatementProvider.class))).thenReturn(1);

        service.updatePayOrder(123L, "trade-1", 1);

        verify(mapper).update(any(UpdateStatementProvider.class));
        verify(userService).addAmount(10L, 200);
    }

    @Test
    void 更新订单影响行数为0时不增加余额() {
        when(mapper.selectOne(any(SelectStatementProvider.class))).thenReturn(Optional.of(pendingOrder()));
        when(mapper.update(any(UpdateStatementProvider.class))).thenReturn(0);

        service.updatePayOrder(123L, "trade-1", 1);

        verify(mapper).update(any(UpdateStatementProvider.class));
        verify(userService, never()).addAmount(anyLong(), anyInt());
    }

    @Test
    void 支付状态非成功时不更新订单() {
        when(mapper.selectOne(any(SelectStatementProvider.class))).thenReturn(Optional.of(pendingOrder()));

        service.updatePayOrder(123L, "trade-1", 0);

        verify(mapper, never()).update(any(UpdateStatementProvider.class));
        verifyNoInteractions(userService);
    }

    @Test
    void 订单已成功时重复回调幂等不处理() {
        OrderPay order = pendingOrder();
        order.setPayStatus((byte) 1);
        when(mapper.selectOne(any(SelectStatementProvider.class))).thenReturn(Optional.of(order));

        service.updatePayOrder(123L, "trade-1", 1);

        verify(mapper, never()).update(any(UpdateStatementProvider.class));
        verifyNoInteractions(userService);
    }

    @Test
    void 订单不存在时抛出空指针异常记录当前行为() {
        when(mapper.selectOne(any(SelectStatementProvider.class))).thenReturn(Optional.empty());

        assertThrows(NullPointerException.class, () -> service.updatePayOrder(999L, "trade", 1));
        verify(mapper, never()).update(any(UpdateStatementProvider.class));
    }
}
