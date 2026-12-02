package com.java2nb.novel.service;

import com.java2nb.novel.mapper.AdminOrderPayQueryMapper;
import com.java2nb.novel.mapper.OrderPayMapper;
import com.java2nb.novel.vo.AdminOrderPayVO;
import io.github.xxyopen.web.exception.BusinessException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

/**
 * OrderService 单元测试：支付订单只读查询与删除入口拦截。
 */
class OrderServiceTest {

    private OrderPayMapper orderPayMapper;
    private AdminOrderPayQueryMapper queryMapper;
    private OrderService service;

    @BeforeEach
    void setUp() {
        orderPayMapper = mock(OrderPayMapper.class);
        queryMapper = mock(AdminOrderPayQueryMapper.class);
        service = new OrderService(orderPayMapper, queryMapper);
    }

    @Test
    void 支付列表应包装查询结果并传入过滤参数() {
        when(queryMapper.listAll("关键词", 12L)).thenReturn(List.of(new AdminOrderPayVO()));
        assertNotNull(service.payList("关键词", 12L, 1, 10));
        verify(queryMapper).listAll("关键词", 12L);
    }

    @Test
    void 支付详情应直接返回查询结果() {
        AdminOrderPayVO vo = new AdminOrderPayVO();
        when(queryMapper.getById(7L)).thenReturn(vo);
        assertSame(vo, service.payGet(7L));
        verify(queryMapper).getById(7L);
    }

    @Test
    void 单条与批量删除均应被拒绝() {
        BusinessException one = assertThrows(BusinessException.class, () -> service.payRemove(1L));
        assertEquals("支付订单不支持删除", one.getResultCode().getMsg());
        BusinessException batch = assertThrows(BusinessException.class, () -> service.payBatchRemove("1,2"));
        assertEquals("支付订单不支持删除", batch.getResultCode().getMsg());
        verifyNoInteractions(orderPayMapper);
    }
}
