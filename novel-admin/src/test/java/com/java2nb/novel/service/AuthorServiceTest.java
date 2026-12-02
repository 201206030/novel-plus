package com.java2nb.novel.service;

import com.java2nb.novel.entity.Author;
import com.java2nb.novel.entity.AuthorCode;
import com.java2nb.novel.mapper.AuthorCodeMapper;
import com.java2nb.novel.mapper.AuthorMapper;
import io.github.xxyopen.web.exception.BusinessException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

/**
 * AuthorService 单元测试：作者只读/封禁与邀请码生成、校验。
 */
class AuthorServiceTest {

    private AuthorMapper authorMapper;
    private AuthorCodeMapper codeMapper;
    private AuthorService service;

    @BeforeEach
    void setUp() {
        authorMapper = mock(AuthorMapper.class);
        codeMapper = mock(AuthorCodeMapper.class);
        service = new AuthorService(authorMapper, codeMapper);
    }

    @Test
    void 作者列表应包装分页结果() {
        when(authorMapper.select(any())).thenReturn(List.of(new Author()));
        assertNotNull(service.authorList(null, 1, 10));
        verify(authorMapper).select(any());
    }

    @Test
    void 作者详情不存在应抛业务异常() {
        when(authorMapper.selectByPrimaryKey(1L)).thenReturn(Optional.empty());
        assertEquals("作者不存在", assertThrows(BusinessException.class,
                () -> service.authorGet(1L)).getResultCode().getMsg());
    }

    @Test
    void 作者新增修改删除均被拒绝() {
        assertEquals("作者列表不支持新增", assertThrows(BusinessException.class,
                () -> service.authorSave(new Author())).getResultCode().getMsg());
        assertEquals("作者列表不支持修改，仅可封禁或解禁", assertThrows(BusinessException.class,
                () -> service.authorUpdate(new Author())).getResultCode().getMsg());
        assertEquals("作者列表不支持删除", assertThrows(BusinessException.class,
                () -> service.authorRemove(1L)).getResultCode().getMsg());
        assertEquals("作者列表不支持删除", assertThrows(BusinessException.class,
                () -> service.authorBatchRemove("1,2")).getResultCode().getMsg());
    }

    @Test
    void 作者状态仅允许0或1且作者必须存在() {
        assertEquals("状态值不合法", assertThrows(BusinessException.class,
                () -> service.authorStatus(1L, null)).getResultCode().getMsg());
        assertEquals("状态值不合法", assertThrows(BusinessException.class,
                () -> service.authorStatus(1L, (byte) 2)).getResultCode().getMsg());
        when(authorMapper.selectByPrimaryKey(1L)).thenReturn(Optional.empty());
        assertEquals("作者不存在", assertThrows(BusinessException.class,
                () -> service.authorStatus(1L, (byte) 1)).getResultCode().getMsg());

        when(authorMapper.selectByPrimaryKey(1L)).thenReturn(Optional.of(new Author()));
        service.authorStatus(1L, (byte) 1);
        verify(authorMapper).update(any(org.mybatis.dynamic.sql.update.UpdateDSLCompleter.class));
    }

    @Test
    void 邀请码列表与详情应委托Mapper() {
        when(codeMapper.select(any())).thenReturn(List.of(new AuthorCode()));
        assertNotNull(service.codeList(null, 1, 10));
        when(codeMapper.selectByPrimaryKey(2L)).thenReturn(Optional.empty());
        assertEquals("邀请码不存在", assertThrows(BusinessException.class,
                () -> service.codeGet(2L)).getResultCode().getMsg());
    }

    @Test
    void 未填邀请码应随机生成8位并设置默认有效期与未使用状态() {
        when(codeMapper.count(any(org.mybatis.dynamic.sql.select.CountDSLCompleter.class))).thenReturn(0L);
        AuthorCode code = new AuthorCode();
        service.codeSave(code);

        assertNotNull(code.getInviteCode());
        assertEquals(8, code.getInviteCode().length());
        assertNotNull(code.getValidityTime());
        assertTrue(code.getValidityTime().getTime() > System.currentTimeMillis());
        assertEquals((byte) 0, code.getIsUse());
        assertNotNull(code.getCreateTime());
        verify(codeMapper).insertSelective(code);
    }

    @Test
    void 自定义邀请码重复时应拒绝() {
        when(codeMapper.count(any(org.mybatis.dynamic.sql.select.CountDSLCompleter.class))).thenReturn(1L);
        AuthorCode code = new AuthorCode();
        code.setInviteCode("ABC123");
        assertEquals("邀请码已存在，请更换后重新提交", assertThrows(BusinessException.class,
                () -> service.codeSave(code)).getResultCode().getMsg());
        verify(codeMapper, never()).insertSelective(any());
    }

    @Test
    void 自定义邀请码保留原值并拒绝修改() {
        when(codeMapper.count(any(org.mybatis.dynamic.sql.select.CountDSLCompleter.class))).thenReturn(0L);
        AuthorCode code = new AuthorCode();
        code.setInviteCode("MYCODE");
        code.setValidityTime(new java.util.Date());
        service.codeSave(code);
        assertEquals("MYCODE", code.getInviteCode());

        assertEquals("邀请码不支持修改，如需调整请删除后重新新增", assertThrows(BusinessException.class,
                () -> service.codeUpdate(code)).getResultCode().getMsg());
    }

    @Test
    void 邀请码删除与批量删除应委托Mapper() {
        service.codeRemove(5L);
        verify(codeMapper).deleteByPrimaryKey(5L);
        service.codeBatchRemove("1,2,3");
        verify(codeMapper).delete(any(org.mybatis.dynamic.sql.delete.DeleteDSLCompleter.class));
        clearInvocations(codeMapper);
        service.codeBatchRemove(null);
        verify(codeMapper, never()).delete(any(org.mybatis.dynamic.sql.delete.DeleteDSLCompleter.class));
    }
}
