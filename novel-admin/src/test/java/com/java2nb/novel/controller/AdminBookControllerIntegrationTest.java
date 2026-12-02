package com.java2nb.novel.controller;

import com.java2nb.novel.entity.Book;
import com.java2nb.novel.entity.BookCategory;
import com.java2nb.novel.entity.BookIndex;
import com.java2nb.novel.service.BookCategoryService;
import com.java2nb.novel.service.BookService;
import io.github.xxyopen.model.page.PageBean;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.converter.json.MappingJackson2HttpMessageConverter;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/**
 * BookController（后台）集成测试：作品、章节、正文与分类管理。
 */
class AdminBookControllerIntegrationTest {

    private BookService bookService;
    private BookCategoryService bookCategoryService;
    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        bookService = mock(BookService.class);
        bookCategoryService = mock(BookCategoryService.class);
        mockMvc = MockMvcBuilders.standaloneSetup(new BookController(bookService, bookCategoryService))
            .setMessageConverters(new MappingJackson2HttpMessageConverter())
            .build();
    }

    @Test
    void 作品列表使用默认分页() throws Exception {
        when(bookService.bookList(null, 1, 10)).thenReturn(new PageBean<>(1, 10, 0, List.of()));

        mockMvc.perform(get("/book/book/list"))
            .andExpect(jsonPath("$.code").value(200));

        verify(bookService).bookList(null, 1, 10);
    }

    @Test
    void 作品详情与增删改委托() throws Exception {
        mockMvc.perform(get("/book/book/get").param("id", "9")).andExpect(jsonPath("$.code").value(200));
        mockMvc.perform(post("/book/book/save").param("bookName", "长夜行")).andExpect(jsonPath("$.code").value(200));
        mockMvc.perform(post("/book/book/update").param("id", "9").param("bookName", "新书名"))
            .andExpect(jsonPath("$.code").value(200));
        mockMvc.perform(post("/book/book/remove").param("id", "9")).andExpect(jsonPath("$.code").value(200));
        mockMvc.perform(post("/book/book/batchRemove").param("ids", "1,2")).andExpect(jsonPath("$.code").value(200));

        verify(bookService).bookGet(9L);
        verify(bookService).bookSave(any(Book.class));
        verify(bookService).bookUpdate(any(Book.class));
        verify(bookService).bookRemove(9L);
        verify(bookService).bookBatchRemove("1,2");
    }

    @Test
    void 修改作品状态() throws Exception {
        mockMvc.perform(post("/book/book/status").param("id", "9").param("status", "1"))
            .andExpect(jsonPath("$.code").value(200));

        verify(bookService).bookStatus(9L, (byte) 1);
    }

    @Test
    void 一键上线返回上线数量() throws Exception {
        when(bookService.bookOnlineAll()).thenReturn(12);

        mockMvc.perform(post("/book/book/batchOnline"))
            .andExpect(jsonPath("$.data").value(12));

        verify(bookService).bookOnlineAll();
    }

    @Test
    void 下载作品返回文本附件() throws Exception {
        Book book = new Book();
        book.setId(9L);
        book.setBookName("长夜行");
        when(bookService.bookGet(9L)).thenReturn(book);
        when(bookService.bookDownload(9L)).thenReturn("正文内容");

        mockMvc.perform(get("/book/book/download").param("bookId", "9"))
            .andExpect(status().isOk())
            .andExpect(header().string("Content-Disposition", org.hamcrest.Matchers.containsString("attachment")))
            .andExpect(content().string("正文内容"));
    }

    @Test
    void 章节列表按作品分页() throws Exception {
        when(bookService.indexList(9L, null, 1, 10)).thenReturn(new PageBean<>(1, 10, 0, List.of()));

        mockMvc.perform(get("/book/bookIndex/list").param("bookId", "9"))
            .andExpect(jsonPath("$.code").value(200));

        verify(bookService).indexList(9L, null, 1, 10);
    }

    @Test
    void 章节增删改委托() throws Exception {
        mockMvc.perform(get("/book/bookIndex/get").param("id", "3")).andExpect(jsonPath("$.code").value(200));
        mockMvc.perform(post("/book/bookIndex/save").param("bookId", "9").param("indexName", "第一章"))
            .andExpect(jsonPath("$.code").value(200));
        mockMvc.perform(post("/book/bookIndex/update").param("id", "3").param("indexName", "新章节"))
            .andExpect(jsonPath("$.code").value(200));
        mockMvc.perform(post("/book/bookIndex/remove").param("id", "3")).andExpect(jsonPath("$.code").value(200));
        mockMvc.perform(post("/book/bookIndex/batchRemove").param("ids", "3,4"))
            .andExpect(jsonPath("$.code").value(200));

        verify(bookService).indexGet(3L);
        verify(bookService).indexSave(any(BookIndex.class));
        verify(bookService).indexUpdate(any(BookIndex.class));
        verify(bookService).indexRemove(3L);
        verify(bookService).indexBatchRemove("3,4");
    }

    @Test
    void 章节正文读取与保存() throws Exception {
        mockMvc.perform(get("/book/bookContent/get").param("indexId", "3"))
            .andExpect(jsonPath("$.code").value(200));
        mockMvc.perform(post("/book/bookContent/save").param("indexId", "3").param("content", "正文"))
            .andExpect(jsonPath("$.code").value(200));

        verify(bookService).contentGet(3L);
        verify(bookService).contentSave(3L, "正文");
    }

    @Test
    void 分类列表与详情() throws Exception {
        when(bookCategoryService.categoryList(null)).thenReturn(new PageBean<>(1, 100, 0, List.of()));

        mockMvc.perform(get("/book/category/list")).andExpect(jsonPath("$.code").value(200));
        mockMvc.perform(get("/book/category/get").param("id", "2")).andExpect(jsonPath("$.code").value(200));

        verify(bookCategoryService).categoryList(null);
        verify(bookCategoryService).categoryGet(2);
    }

    @Test
    void 分类增删改委托() throws Exception {
        mockMvc.perform(post("/book/category/save").param("name", "玄幻")).andExpect(jsonPath("$.code").value(200));
        mockMvc.perform(post("/book/category/update").param("id", "2").param("name", "仙侠"))
            .andExpect(jsonPath("$.code").value(200));

        verify(bookCategoryService).categorySave(any(BookCategory.class));
        verify(bookCategoryService).categoryUpdate(any(BookCategory.class));
    }
}
