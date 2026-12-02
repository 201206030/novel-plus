package com.java2nb.novel.service.impl;

import com.java2nb.novel.entity.BookContent;
import com.java2nb.novel.mapper.BookContentMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import org.mybatis.dynamic.sql.update.render.UpdateStatementProvider;

/**
 * DbBookContentServiceImpl 数据库存储实现测试
 */
class DbBookContentServiceImplTest {

    private BookContentMapper mapper;
    private DbBookContentServiceImpl service;

    @BeforeEach
    void setUp() {
        mapper = mock(BookContentMapper.class);
        service = new DbBookContentServiceImpl(mapper);
    }

    @Test
    void 批量保存应调用insertMultiple() {
        List<BookContent> contents = List.of(new BookContent(), new BookContent());
        service.saveBookContent(contents, 1L);
        verify(mapper).insertMultiple(contents);
    }

    @Test
    void 单章保存应调用insertSelective() {
        BookContent content = new BookContent();
        service.saveBookContent(content, 1L);
        verify(mapper).insertSelective(content);
    }

    @Test
    void 更新正文应生成按章节ID条件的更新语句() {
        BookContent content = new BookContent();
        content.setIndexId(9L);
        content.setContent("新正文");

        service.updateBookContent(content, 1L);

        verify(mapper).update(any(UpdateStatementProvider.class));
    }
}
