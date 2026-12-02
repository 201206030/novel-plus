package com.java2nb.novel.service.impl;

import com.java2nb.novel.mapper.FrontUserOrderMapper;
import com.java2nb.novel.vo.RechargeRecordVO;
import com.java2nb.novel.vo.SubscribeDetailVO;
import io.github.xxyopen.model.page.PageBean;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

/**
 * UserOrderServiceImpl 集成测试：验证 Mapper 协作与分页结果封装。
 */
class UserOrderServiceImplIntegrationTest {

    private FrontUserOrderMapper mapper;
    private UserOrderServiceImpl service;

    @BeforeEach
    void setUp() {
        mapper = mock(FrontUserOrderMapper.class);
        service = new UserOrderServiceImpl(mapper);
    }

    @AfterEach
    void tearDown() {
        com.github.pagehelper.PageHelper.clearPage();
    }

    @Test
    void 充值记录分页正常返回并调用Mapper() {
        when(mapper.listRechargeRecord(10L)).thenReturn(List.of(new RechargeRecordVO()));

        PageBean<RechargeRecordVO> page = service.listRechargeRecordByPage(10L, 1, 10);

        assertNotNull(page);
        assertNotNull(page.getList());
        assertEquals(1, page.getList().size());
        verify(mapper).listRechargeRecord(10L);
    }

    @Test
    void 充值记录Mapper返回空列表时返回空页() {
        when(mapper.listRechargeRecord(anyLong())).thenReturn(List.of());

        PageBean<RechargeRecordVO> page = service.listRechargeRecordByPage(20L, 2, 5);

        assertNotNull(page);
        assertTrue(page.getList().isEmpty());
        verify(mapper).listRechargeRecord(20L);
    }

    @Test
    void 订阅明细分页正常返回并调用Mapper() {
        when(mapper.listSubscribeDetail(30L)).thenReturn(List.of(new SubscribeDetailVO(), new SubscribeDetailVO()));

        PageBean<SubscribeDetailVO> page = service.listSubscribeDetailByPage(30L, 1, 20);

        assertNotNull(page);
        assertEquals(2, page.getList().size());
        verify(mapper).listSubscribeDetail(30L);
    }

    @Test
    void 订阅明细Mapper返回空列表时返回空页() {
        when(mapper.listSubscribeDetail(anyLong())).thenReturn(List.of());

        PageBean<SubscribeDetailVO> page = service.listSubscribeDetailByPage(40L, 3, 8);

        assertNotNull(page);
        assertTrue(page.getList().isEmpty());
        verify(mapper).listSubscribeDetail(40L);
    }
}
