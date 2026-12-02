package com.java2nb.novel.service;

import com.java2nb.novel.entity.BookCategory;
import com.java2nb.novel.mapper.BookCategoryMapper;
import com.java2nb.novel.mapper.BookMapper;
import io.github.xxyopen.web.exception.BusinessException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

/**
 * BookCategoryService 单元测试：分类校验、内置分类保护、改名同步与批量删除前置校验。
 */
class BookCategoryServiceTest {

    private BookCategoryMapper categoryMapper;
    private BookMapper bookMapper;
    private BookCategoryService service;

    @BeforeEach
    void setUp() {
        categoryMapper = mock(BookCategoryMapper.class);
        bookMapper = mock(BookMapper.class);
        service = new BookCategoryService(categoryMapper, bookMapper);
    }

    private BookCategory category(Integer id, String name, Byte direction, Byte sort) {
        BookCategory c = new BookCategory();
        c.setId(id);
        c.setName(name);
        c.setWorkDirection(direction);
        c.setSort(sort);
        return c;
    }

    @Test
    void 分类列表应一次性返回全部且不分页() {
        when(categoryMapper.select(any())).thenReturn(List.of(category(1, "玄幻", (byte) 0, (byte) 0)));
        var page = service.categoryList(null);
        assertEquals(1, page.getPageNum());
        assertEquals(1, page.getPageSize());
        assertEquals(1, page.getTotal());
    }

    @Test
    void 分类详情不存在应抛业务异常() {
        when(categoryMapper.selectByPrimaryKey(9)).thenReturn(Optional.empty());
        assertEquals("分类不存在", assertThrows(BusinessException.class,
                () -> service.categoryGet(9)).getResultCode().getMsg());
    }

    @Test
    void 新增分类应校验名称长度频道与排序号() {
        assertEquals("分类名称不能为空", assertThrows(BusinessException.class,
                () -> service.categorySave(category(null, " ", (byte) 0, null))).getResultCode().getMsg());
        assertEquals("分类名称不能超过10个字符", assertThrows(BusinessException.class,
                () -> service.categorySave(category(null, "十二个字符的分类名称哦", (byte) 0, null))).getResultCode().getMsg());
        assertEquals("作品方向不合法，只能为男频或女频", assertThrows(BusinessException.class,
                () -> service.categorySave(category(null, "名称", (byte) 9, null))).getResultCode().getMsg());
        assertEquals("排序号不能为负数", assertThrows(BusinessException.class,
                () -> service.categorySave(category(null, "名称", (byte) 0, (byte) -1))).getResultCode().getMsg());
    }

    @Test
    void 同频道重名应拒绝新增() {
        when(categoryMapper.select(any())).thenReturn(List.of(category(5, "同名", (byte) 0, (byte) 0)));
        assertEquals("同频道下已存在名称为【同名】的分类", assertThrows(BusinessException.class,
                () -> service.categorySave(category(null, "同名", (byte) 0, null))).getResultCode().getMsg());
    }

    @Test
    void 未填排序号应排到本频道末尾() {
        // 首次调用为重名查询（返回空表示不重名），随后为同频道最大排序查询
        when(categoryMapper.select(any())).thenReturn(List.of(),
                List.of(category(5, "A", (byte) 0, (byte) 2), category(6, "B", (byte) 0, (byte) 4)));
        BookCategory c = category(null, "新分类", (byte) 0, null);
        service.categorySave(c);
        assertEquals((byte) 5, c.getSort());
        assertNotNull(c.getCreateTime());
        assertNotNull(c.getUpdateTime());
        verify(categoryMapper).insertSelective(c);
    }

    @Test
    void 修改分类时频道不可变且改名需查重同步小说冗余分类名() {
        BookCategory exist = category(8, "旧名", (byte) 0, (byte) 1);
        when(categoryMapper.selectByPrimaryKey(8)).thenReturn(Optional.of(exist));
        BookCategory update = category(8, "旧名", (byte) 1, (byte) 1);
        assertEquals("分类所属频道创建后不可修改", assertThrows(BusinessException.class,
                () -> service.categoryUpdate(update)).getResultCode().getMsg());

        when(categoryMapper.select(any())).thenReturn(List.of());
        BookCategory renamed = category(8, "新名", (byte) 0, (byte) 1);
        service.categoryUpdate(renamed);
        verify(categoryMapper).updateByPrimaryKeySelective(renamed);
        verify(bookMapper).update(any(org.mybatis.dynamic.sql.update.UpdateDSLCompleter.class));
        assertNotNull(renamed.getUpdateTime());
    }

    @Test
    void 内置分类禁止删除且被小说引用时禁止删除() {
        when(categoryMapper.selectByPrimaryKey(7))
                .thenReturn(Optional.of(category(7, "玄幻", (byte) 0, (byte) 1)));
        assertEquals("内置分类不允许删除，可以修改名称或排序", assertThrows(BusinessException.class,
                () -> service.categoryRemove(7)).getResultCode().getMsg());
        verify(categoryMapper, never()).deleteByPrimaryKey(anyInt());

        // 单条删除仅校验内置分类；被小说引用的拦截在批量删除路径中生效
        when(categoryMapper.selectByPrimaryKey(8)).thenReturn(Optional.of(category(8, "自定义", (byte) 0, (byte) 0)));
        when(bookMapper.count(any(org.mybatis.dynamic.sql.select.CountDSLCompleter.class))).thenReturn(2L);
        assertEquals("分类【自定义】下仍有 2 本小说，无法删除", assertThrows(BusinessException.class,
                () -> service.categoryBatchRemove("8")).getResultCode().getMsg());
    }

    @Test
    void 可删除未被引用的自定义分类() {
        when(categoryMapper.selectByPrimaryKey(8)).thenReturn(Optional.of(category(8, "自定义", (byte) 0, (byte) 0)));
        when(bookMapper.count(any(org.mybatis.dynamic.sql.select.CountDSLCompleter.class))).thenReturn(0L);
        service.categoryRemove(8);
        verify(categoryMapper).deleteByPrimaryKey(8);
    }

    @Test
    void 批量删除混入内置分类应整批拒绝() {
        assertEquals("内置分类不允许删除，可以修改名称或排序", assertThrows(BusinessException.class,
                () -> service.categoryBatchRemove("8,7")).getResultCode().getMsg());
        verify(categoryMapper, never()).delete(any(org.mybatis.dynamic.sql.delete.DeleteDSLCompleter.class));
    }
}
