package com.java2nb.novel.service.impl;

import com.java2nb.novel.entity.BookContent;
import com.java2nb.novel.mapper.BookContentMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

/**
 * DbBookContentServiceImpl 集成测试：验证按目录ID查询正文的 Mapper 协作与空结果行为。
 */
class DbBookContentServiceImplIntegrationTest {

    private BookContentMapper mapper;
    private DbBookContentServiceImpl service;

    @BeforeEach
    void setUp() {
        mapper = mock(BookContentMapper.class);
        service = new DbBookContentServiceImpl(mapper);
    }

    @Test
    void 查询正文返回Mapper第一条记录() {
        BookContent content = new BookContent();
        content.setId(11L);
        content.setIndexId(22L);
        content.setContent("第一章正文");
        when(mapper.selectMany(any())).thenReturn(List.of(content));

        BookContent result = service.queryBookContent(1L, 22L);

        assertNotNull(result);
        assertEquals("第一章正文", result.getContent());
        assertEquals(22L, result.getIndexId());
        verify(mapper).selectMany(any());
    }

    @Test
    void 查询正文结果为空时抛出越界异常记录当前行为() {
        when(mapper.selectMany(any())).thenReturn(List.of());

        assertThrows(IndexOutOfBoundsException.class, () -> service.queryBookContent(1L, 999L));
        verify(mapper).selectMany(any());
    }

    @Test
    void Mapper抛异常时向外传播() {
        when(mapper.selectMany(any())).thenThrow(new RuntimeException("db down"));

        RuntimeException ex = assertThrows(RuntimeException.class, () -> service.queryBookContent(1L, 2L));
        assertEquals("db down", ex.getMessage());
    }
}
