package com.java2nb.novel.service.impl;

import com.java2nb.novel.entity.Book;
import com.java2nb.novel.entity.BookCategory;
import com.java2nb.novel.entity.BookContent;
import com.java2nb.novel.entity.BookIndex;
import com.java2nb.novel.mapper.BookCategoryMapper;
import com.java2nb.novel.mapper.BookContentMapper;
import com.java2nb.novel.mapper.CrawlBookIndexMapper;
import com.java2nb.novel.mapper.CrawlBookMapper;
import com.java2nb.novel.service.BookContentService;
import com.java2nb.novel.utils.Constants;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mybatis.dynamic.sql.select.render.SelectStatementProvider;
import org.mybatis.dynamic.sql.update.render.UpdateStatementProvider;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import org.mybatis.dynamic.sql.select.CountDSLCompleter;

/**
 * BookServiceImpl 章节入库、更新与分类排序测试
 */
class BookServiceImplTest {

    private CrawlBookMapper bookMapper;
    private BookCategoryMapper categoryMapper;
    private CrawlBookIndexMapper indexMapper;
    private BookContentService dbContentService;
    private BookContentService txtContentService;
    private BookServiceImpl service;

    @BeforeEach
    void setUp() {
        bookMapper = mock(CrawlBookMapper.class);
        categoryMapper = mock(BookCategoryMapper.class);
        indexMapper = mock(CrawlBookIndexMapper.class);
        dbContentService = mock(BookContentService.class);
        txtContentService = mock(BookContentService.class);
        Map<String, BookContentService> contentServices = new HashMap<>();
        contentServices.put("db", dbContentService);
        contentServices.put("txt", txtContentService);
        service = new BookServiceImpl(bookMapper, categoryMapper, indexMapper, contentServices);
        ReflectionTestUtils.setField(service, "storageType", "db");
    }

    @Test
    void 新书入库应设置默认字段并写入内容() {
        when(bookMapper.count(any(SelectStatementProvider.class))).thenReturn(0L);
        Book book = new Book();
        book.setId(1L);
        book.setBookName("书名");
        book.setAuthorName("作者");
        BookIndex index = new BookIndex();
        BookContent content = new BookContent();

        service.saveBookAndIndexAndContent(book, List.of(index), List.of(content));

        assertEquals((byte) 1, book.getStatus());
        assertEquals("/images/default.gif", book.getPicUrl());
        assertNotNull(book.getCreateTime());
        assertEquals("db", index.getStorageType());
        assertEquals((byte) 1, index.getStatus());
        verify(bookMapper).insertSelective(book);
        verify(indexMapper).insertMultiple(anyList());
        verify(dbContentService).saveBookContent(anyList(), eq(1L));
    }

    @Test
    void 已存在的书不应重复入库() {
        when(bookMapper.count(any(SelectStatementProvider.class))).thenReturn(1L);
        Book book = new Book();
        book.setId(1L);

        service.saveBookAndIndexAndContent(book, List.of(new BookIndex()), List.of(new BookContent()));

        verify(bookMapper, never()).insertSelective(any());
        verify(indexMapper, never()).insertMultiple(anyList());
    }

    @Test
    void 无章节时不应入库() {
        when(bookMapper.count(any(SelectStatementProvider.class))).thenReturn(0L);
        service.saveBookAndIndexAndContent(new Book(), List.of(), List.of());
        verify(bookMapper, never()).insertSelective(any());
    }

    @Test
    void 分类应按频道与排序号排序() {
        BookCategory maleLater = new BookCategory();
        maleLater.setWorkDirection((byte) 1);
        maleLater.setSort((byte) 2);
        BookCategory female = new BookCategory();
        female.setWorkDirection((byte) 0);
        female.setSort((byte) 5);
        BookCategory maleFirst = new BookCategory();
        maleFirst.setWorkDirection((byte) 0);
        maleFirst.setSort((byte) 1);
        when(categoryMapper.selectMany(any()))
            .thenReturn(new ArrayList<>(List.of(maleLater, female, maleFirst)));

        assertEquals(List.of(maleFirst, female, maleLater), service.queryAllCategory());
    }

    @Test
    void 查询作品方向无结果时应返回零() {
        when(categoryMapper.selectMany(any())).thenReturn(List.of());
        assertEquals((byte) 0, service.queryWorkDirectionByCatId(9));
    }

    @Test
    void 更新章节应区分新增与已存在() {
        BookIndex existingIndex = new BookIndex();
        existingIndex.setIndexNum(0);
        BookIndex addedIndex = new BookIndex();
        addedIndex.setIndexNum(1);
        BookIndex oldIndex = new BookIndex();
        oldIndex.setStorageType("txt");
        Map<Integer, BookIndex> existMap = new HashMap<>();
        existMap.put(0, oldIndex);
        BookContent existingContent = new BookContent();
        BookContent addedContent = new BookContent();
        Book book = new Book();
        book.setId(2L);
        book.setBookName("书名");
        book.setAuthorName("作者");
        book.setVisitCount(Constants.VISIT_COUNT_DEFAULT);

        service.updateBookAndIndexAndContent(book, List.of(existingIndex, addedIndex),
            List.of(existingContent, addedContent), existMap);

        verify(indexMapper).updateByPrimaryKeySelective(existingIndex);
        verify(txtContentService).updateBookContent(existingContent, 2L);
        verify(indexMapper).insertSelective(addedIndex);
        verify(dbContentService).saveBookContent(addedContent, 2L);
        assertEquals("db", addedIndex.getStorageType());
        assertNull(book.getBookName());
        assertNull(book.getAuthorName());
        assertNull(book.getVisitCount());
        verify(bookMapper).updateByPrimaryKeySelective(book);
    }

    @Test
    void 应按存储类型选择内容服务() {
        Map<Integer, BookIndex> existMap = new HashMap<>();
        BookIndex old = new BookIndex();
        old.setStorageType("txt");
        existMap.put(0, old);
        BookIndex index = new BookIndex();
        index.setIndexNum(0);
        Book book = new Book();
        book.setId(3L);

        service.updateBookAndIndexAndContent(book, List.of(index), List.of(new BookContent()), existMap);

        verify(txtContentService).updateBookContent(any(), eq(3L));
    }

    @Test
    void 更新爬虫属性与最后抓取时间应委托mapper() {
        service.updateCrawlProperties(4L, 5, "bookId");
        verify(bookMapper).update(any(UpdateStatementProvider.class));

        service.updateCrawlLastTime(4L);
        verify(bookMapper).updateByPrimaryKeySelective(any(Book.class));
    }

    @Test
    void 按书名作者查询无结果应返回空() {
        when(bookMapper.selectMany(any())).thenReturn(List.of());
        assertNull(service.queryBookByBookNameAndAuthorName("x", "y"));
    }
}
