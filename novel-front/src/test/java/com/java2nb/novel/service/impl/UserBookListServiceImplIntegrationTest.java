package com.java2nb.novel.service.impl;

import com.java2nb.novel.entity.Book;
import com.java2nb.novel.entity.UserBookList;
import com.java2nb.novel.entity.UserBookListItem;
import com.java2nb.novel.mapper.BookMapper;
import com.java2nb.novel.mapper.FrontUserBookListMapper;
import com.java2nb.novel.vo.BookListVO;
import io.github.xxyopen.web.exception.BusinessException;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

/**
 * UserBookListServiceImpl 集成测试：覆盖书单创建/更新/删除、归属校验、明细与条目增删的协作规则。
 */
class UserBookListServiceImplIntegrationTest {

    private FrontUserBookListMapper mapper;
    private BookMapper bookMapper;
    private UserBookListServiceImpl service;

    @BeforeEach
    void setUp() {
        mapper = mock(FrontUserBookListMapper.class);
        bookMapper = mock(BookMapper.class);
        service = new UserBookListServiceImpl(mapper, bookMapper);
    }

    @AfterEach
    void tearDown() {
        com.github.pagehelper.PageHelper.clearPage();
    }

    private BookListVO ownedList() {
        BookListVO vo = new BookListVO();
        vo.setId(50L);
        vo.setUserId(7L);
        vo.setStatus((byte) 1);
        return vo;
    }

    private void stubOwner() {
        when(mapper.getById(50L)).thenReturn(ownedList());
    }

    @Test
    void 创建书单成功并回填生成ID() {
        doAnswer(inv -> {
            ((UserBookList) inv.getArgument(0)).setId(77L);
            return 1;
        }).when(mapper).insertBookList(any());

        Long id = service.createBookList(7L, "  我的书单  ", " 简介 ");

        assertEquals(77L, id);
        ArgumentCaptor<UserBookList> captor = ArgumentCaptor.forClass(UserBookList.class);
        verify(mapper).insertBookList(captor.capture());
        assertEquals(7L, captor.getValue().getUserId());
        assertEquals("我的书单", captor.getValue().getListName());
        assertEquals("简介", captor.getValue().getDescription());
        assertEquals(0, captor.getValue().getBookCount());
        assertEquals((byte) 1, captor.getValue().getStatus());
        assertNotNull(captor.getValue().getCreateTime());
    }

    @Test
    void 创建书单名称为空时抛异常() {
        assertThrows(BusinessException.class, () -> service.createBookList(7L, "  ", null));
        verify(mapper, never()).insertBookList(any());
    }

    @Test
    void 创建书单名称重名时抛异常() {
        when(mapper.countByName(7L, "同名", null)).thenReturn(1);
        assertThrows(BusinessException.class, () -> service.createBookList(7L, "同名", null));
    }

    @Test
    void 创建书单简介超长时抛异常() {
        assertThrows(BusinessException.class, () -> service.createBookList(7L, "书单", "a".repeat(301)));
        verify(mapper, never()).insertBookList(any());
    }

    @Test
    void 更新书单成功委托Mapper() {
        stubOwner();
        when(mapper.countByName(7L, "新名", 50L)).thenReturn(0);

        service.updateBookList(7L, 50L, " 新名 ", "新简介");

        ArgumentCaptor<UserBookList> captor = ArgumentCaptor.forClass(UserBookList.class);
        verify(mapper).updateBookList(captor.capture());
        assertEquals(50L, captor.getValue().getId());
        assertEquals("新名", captor.getValue().getListName());
        assertNotNull(captor.getValue().getUpdateTime());
    }

    @Test
    void 更新他人书单时抛异常() {
        BookListVO other = ownedList();
        other.setUserId(8L);
        when(mapper.getById(50L)).thenReturn(other);

        assertThrows(BusinessException.class, () -> service.updateBookList(7L, 50L, "新名", null));
        verify(mapper, never()).updateBookList(any());
    }

    @Test
    void 删除书单成功委托软删除() {
        stubOwner();
        service.deleteBookList(7L, 50L);
        verify(mapper).softDeleteById(50L);
    }

    @Test
    void 删除不存在的书单抛异常() {
        when(mapper.getById(50L)).thenReturn(null);
        assertThrows(BusinessException.class, () -> service.deleteBookList(7L, 50L));
        verify(mapper, never()).softDeleteById(anyLong());
    }

    @Test
    void 我的书单分页返回Mapper数据() {
        when(mapper.listMine(7L)).thenReturn(List.of(ownedList()));
        var page = service.listMinePage(7L, 1, 10);
        assertEquals(1, page.getList().size());
        verify(mapper).listMine(7L);
    }

    @Test
    void 广场书单分页返回Mapper数据() {
        when(mapper.listPlaza()).thenReturn(List.of(ownedList()));
        var page = service.listPlazaPage(1, 10);
        assertEquals(1, page.getList().size());
        verify(mapper).listPlaza();
    }

    @Test
    void 书单详情补充条目与归属标识() {
        BookListVO vo = ownedList();
        when(mapper.getById(50L)).thenReturn(vo);
        when(mapper.listItems(50L)).thenReturn(List.of());

        BookListVO result = service.detail(50L, 7L);

        assertNotNull(result.getItems());
        assertTrue(result.getIsMyList());
        verify(mapper).listItems(50L);
    }

    @Test
    void 书单详情已下架时抛异常() {
        BookListVO vo = ownedList();
        vo.setStatus((byte) 0);
        when(mapper.getById(50L)).thenReturn(vo);

        assertThrows(BusinessException.class, () -> service.detail(50L, 7L));
        verify(mapper, never()).listItems(anyLong());
    }

    @Test
    void 添加书籍成功插入条目并增加计数() {
        stubOwner();
        when(bookMapper.selectByPrimaryKey(88L)).thenReturn(Optional.of(new Book()));
        when(mapper.existsItem(50L, 88L)).thenReturn(0);

        service.addBook(7L, 50L, 88L, "  备注 ");

        ArgumentCaptor<UserBookListItem> captor = ArgumentCaptor.forClass(UserBookListItem.class);
        verify(mapper).insertItem(captor.capture());
        assertEquals(50L, captor.getValue().getListId());
        assertEquals(88L, captor.getValue().getBookId());
        assertEquals("备注", captor.getValue().getRemark());
        verify(mapper).addBookCount(50L, 1);
    }

    @Test
    void 添加不存在的书籍时抛异常() {
        stubOwner();
        when(bookMapper.selectByPrimaryKey(88L)).thenReturn(Optional.empty());

        assertThrows(BusinessException.class, () -> service.addBook(7L, 50L, 88L, null));
        verify(mapper, never()).insertItem(any());
    }

    @Test
    void 添加重复书籍时抛异常() {
        stubOwner();
        when(bookMapper.selectByPrimaryKey(88L)).thenReturn(Optional.of(new Book()));
        when(mapper.existsItem(50L, 88L)).thenReturn(1);

        assertThrows(BusinessException.class, () -> service.addBook(7L, 50L, 88L, null));
        verify(mapper, never()).insertItem(any());
    }

    @Test
    void 移除书籍成功时扣减计数() {
        stubOwner();
        when(mapper.deleteItem(50L, 88L)).thenReturn(1);

        service.removeBook(7L, 50L, 88L);

        verify(mapper).deleteItem(50L, 88L);
        verify(mapper).addBookCount(50L, -1);
    }

    @Test
    void 移除不存在的书籍不扣减计数() {
        stubOwner();
        when(mapper.deleteItem(50L, 88L)).thenReturn(0);

        service.removeBook(7L, 50L, 88L);

        verify(mapper, never()).addBookCount(anyLong(), anyInt());
    }
}
