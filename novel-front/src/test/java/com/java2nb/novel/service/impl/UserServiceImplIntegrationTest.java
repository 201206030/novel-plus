package com.java2nb.novel.service.impl;

import com.java2nb.novel.core.bean.UserDetails;
import com.java2nb.novel.entity.*;
import com.java2nb.novel.mapper.*;
import io.github.xxyopen.util.MD5Util;
import io.github.xxyopen.web.exception.BusinessException;
import org.apache.commons.codec.Charsets;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.util.Date;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;
import com.java2nb.novel.vo.BookShelfVO;
import com.java2nb.novel.vo.BookReadHistoryVO;
import org.mybatis.dynamic.sql.select.render.SelectStatementProvider;
import org.mybatis.dynamic.sql.update.render.UpdateStatementProvider;
import org.mybatis.dynamic.sql.delete.render.DeleteStatementProvider;
import org.mybatis.dynamic.sql.select.CountDSLCompleter;

/**
 * UserServiceImpl 集成测试：覆盖注册登录、书架/阅读历史、反馈、余额购买与统计查询的 Mapper 协作。
 */
class UserServiceImplIntegrationTest {

    private FrontUserMapper userMapper;
    private FrontUserBookshelfMapper userBookshelfMapper;
    private FrontUserReadHistoryMapper userReadHistoryMapper;
    private UserFeedbackMapper userFeedbackMapper;
    private UserBuyRecordMapper userBuyRecordMapper;
    private UserServiceImpl service;

    @BeforeEach
    void setUp() {
        userMapper = mock(FrontUserMapper.class);
        userBookshelfMapper = mock(FrontUserBookshelfMapper.class);
        userReadHistoryMapper = mock(FrontUserReadHistoryMapper.class);
        userFeedbackMapper = mock(UserFeedbackMapper.class);
        userBuyRecordMapper = mock(UserBuyRecordMapper.class);
        service = new UserServiceImpl(userMapper, userBookshelfMapper, userReadHistoryMapper,
            userFeedbackMapper, userBuyRecordMapper);
    }

    @AfterEach
    void tearDown() {
        com.github.pagehelper.PageHelper.clearPage();
    }

    private User userWithBalance(long balance) {
        User user = new User();
        user.setId(1L);
        user.setUsername("test");
        user.setAccountBalance(balance);
        user.setNickName("昵称");
        return user;
    }

    @Test
    void 注册用户名已存在时抛异常() {
        when(userMapper.count(any(SelectStatementProvider.class))).thenReturn(1L);
        User user = new User();
        user.setUsername("exists");
        user.setPassword("123");
        assertThrows(BusinessException.class, () -> service.register(user));
        verify(userMapper, never()).insertSelective(any());
    }

    @Test
    void 注册成功时加密密码赠送余额并返回用户信息() {
        when(userMapper.count(any(SelectStatementProvider.class))).thenReturn(0L);
        User form = new User();
        form.setUsername("new");
        form.setPassword("123");

        UserDetails details = service.register(form);

        assertNotNull(details);
        assertNotNull(details.getId());
        assertEquals("new", details.getUsername());
        assertNotNull(details.getNickName());
        ArgumentCaptor<User> captor = ArgumentCaptor.forClass(User.class);
        verify(userMapper).insertSelective(captor.capture());
        assertEquals(MD5Util.MD5Encode("123", Charsets.UTF_8.name()), captor.getValue().getPassword());
        assertEquals(20L, captor.getValue().getAccountBalance());
        assertNotNull(captor.getValue().getCreateTime());
    }

    @Test
    void 登录用户名密码错误时抛异常() {
        when(userMapper.selectMany(any())).thenReturn(List.of());
        User user = new User();
        user.setUsername("x");
        user.setPassword("y");
        assertThrows(BusinessException.class, () -> service.login(user));
    }

    @Test
    void 登录账号被封禁时抛异常() {
        User banned = userWithBalance(0);
        banned.setStatus((byte) 1);
        when(userMapper.selectMany(any())).thenReturn(List.of(banned));
        User user = new User();
        user.setUsername("test");
        user.setPassword("y");
        assertThrows(BusinessException.class, () -> service.login(user));
    }

    @Test
    void 登录成功返回用户详情() {
        when(userMapper.selectMany(any())).thenReturn(List.of(userWithBalance(0)));
        User user = new User();
        user.setUsername("test");
        user.setPassword("123");

        UserDetails details = service.login(user);

        assertEquals(1L, details.getId());
        assertEquals("昵称", details.getNickName());
        assertEquals("test", details.getUsername());
    }

    @Test
    void 查询是否在书架委托Count() {
        when(userBookshelfMapper.count(any(SelectStatementProvider.class))).thenReturn(1L);
        assertTrue(service.queryIsInShelf(1L, 2L));
        verify(userBookshelfMapper).count(any(SelectStatementProvider.class));
    }

    @Test
    void 加入书架未在书架时插入记录() {
        when(userBookshelfMapper.count(any(SelectStatementProvider.class))).thenReturn(0L);

        service.addToBookShelf(1L, 2L, 3L);

        ArgumentCaptor<UserBookshelf> captor = ArgumentCaptor.forClass(UserBookshelf.class);
        verify(userBookshelfMapper).insert(captor.capture());
        assertEquals(1L, captor.getValue().getUserId());
        assertEquals(2L, captor.getValue().getBookId());
        assertEquals(3L, captor.getValue().getPreContentId());
    }

    @Test
    void 加入书架已在书架时不重复插入() {
        when(userBookshelfMapper.count(any(SelectStatementProvider.class))).thenReturn(1L);
        service.addToBookShelf(1L, 2L, 3L);
        verify(userBookshelfMapper, never()).insert(any(UserBookshelf.class));
    }

    @Test
    void 移出书架委托Mapper删除() {
        service.removeFromBookShelf(1L, 2L);
        verify(userBookshelfMapper).delete(any(DeleteStatementProvider.class));
    }

    @Test
    void 书架分页返回Mapper数据() {
        when(userBookshelfMapper.listBookShelf(1L)).thenReturn(List.of(new BookShelfVO()));
        var page = service.listBookShelfByPage(1L, 1, 10);
        assertEquals(1, page.getList().size());
        verify(userBookshelfMapper).listBookShelf(1L);
    }

    @Test
    void 添加阅读历史执行删除插入与书架更新() {
        service.addReadHistory(1L, 2L, 3L);
        verify(userReadHistoryMapper).delete(any(DeleteStatementProvider.class));
        ArgumentCaptor<UserReadHistory> captor = ArgumentCaptor.forClass(UserReadHistory.class);
        verify(userReadHistoryMapper).insertSelective(captor.capture());
        assertEquals(2L, captor.getValue().getBookId());
        assertEquals(3L, captor.getValue().getPreContentId());
        verify(userBookshelfMapper).update(any(UpdateStatementProvider.class));
    }

    @Test
    void 提交反馈委托Mapper插入() {
        service.addFeedBack(1L, "反馈内容");
        ArgumentCaptor<UserFeedback> captor = ArgumentCaptor.forClass(UserFeedback.class);
        verify(userFeedbackMapper).insertSelective(captor.capture());
        assertEquals("反馈内容", captor.getValue().getContent());
        assertEquals(1L, captor.getValue().getUserId());
    }

    @Test
    void 反馈分页返回Mapper数据() {
        UserFeedback feedback = new UserFeedback();
        feedback.setContent("内容");
        when(userFeedbackMapper.selectMany(any())).thenReturn(List.of(feedback));
        var page = service.listUserFeedBackByPage(1L, 1, 10);
        assertEquals(1, page.getList().size());
    }

    @Test
    void 查询用户信息返回第一条() {
        when(userMapper.selectMany(any())).thenReturn(List.of(userWithBalance(88L)));
        assertEquals(88L, service.userInfo(1L).getAccountBalance());
    }

    @Test
    void 查询用户信息为空时抛出越界异常记录当前行为() {
        when(userMapper.selectMany(any())).thenReturn(List.of());
        assertThrows(IndexOutOfBoundsException.class, () -> service.userInfo(1L));
    }

    @Test
    void 阅读历史分页返回Mapper数据() {
        when(userReadHistoryMapper.listReadHistory(1L)).thenReturn(List.of(new BookReadHistoryVO()));
        var page = service.listReadHistoryByPage(1L, 1, 10);
        assertEquals(1, page.getList().size());
        verify(userReadHistoryMapper).listReadHistory(1L);
    }

    @Test
    void 更新用户信息设置ID与时间() {
        User form = new User();
        form.setNickName("新昵称");
        service.updateUserInfo(1L, form);
        assertEquals(1L, form.getId());
        assertNotNull(form.getUpdateTime());
        verify(userMapper).updateByPrimaryKeySelective(form);
    }

    @Test
    void 修改密码旧密码错误时抛异常() {
        User stored = userWithBalance(0);
        stored.setPassword(MD5Util.MD5Encode("right", Charsets.UTF_8.name()));
        when(userMapper.selectMany(any())).thenReturn(List.of(stored));

        assertThrows(BusinessException.class, () -> service.updatePassword(1L, "wrong", "new"));
        verify(userMapper, never()).update(any(UpdateStatementProvider.class));
    }

    @Test
    void 修改密码成功时加密新密码并落库() {
        User stored = userWithBalance(0);
        stored.setPassword(MD5Util.MD5Encode("old", Charsets.UTF_8.name()));
        when(userMapper.selectMany(any())).thenReturn(List.of(stored));

        service.updatePassword(1L, "old", "new");

        ArgumentCaptor<UpdateStatementProvider> captor = ArgumentCaptor.forClass(UpdateStatementProvider.class);
        verify(userMapper).update(captor.capture());
        assertTrue(captor.getValue().getParameters().containsValue(MD5Util.MD5Encode("new", Charsets.UTF_8.name())));
    }

    @Test
    void 增加余额委托Mapper() {
        service.addAmount(1L, 100);
        verify(userMapper).addUserBalance(1L, 100);
    }

    @Test
    void 查询是否购买章节委托Count() {
        when(userBuyRecordMapper.count(any(CountDSLCompleter.class))).thenReturn(1L);
        assertTrue(service.queryIsBuyBookIndex(1L, 2L));
        verify(userBuyRecordMapper).count(any(CountDSLCompleter.class));
    }

    @Test
    void 购买章节余额不足时抛异常() {
        when(userMapper.selectMany(any())).thenReturn(List.of(userWithBalance(5L)));
        UserBuyRecord record = new UserBuyRecord();
        record.setBuyAmount(10);
        assertThrows(BusinessException.class, () -> service.buyBookIndex(1L, record));
        verify(userMapper, never()).addUserBalance(anyLong(), anyInt());
    }

    @Test
    void 购买章节成功时插入记录并扣减余额() {
        when(userMapper.selectMany(any())).thenReturn(List.of(userWithBalance(100L)));
        when(userMapper.addUserBalance(1L, -20)).thenReturn(1);
        UserBuyRecord record = new UserBuyRecord();
        record.setBuyAmount(20);

        service.buyBookIndex(1L, record);

        verify(userBuyRecordMapper).insertSelective(record);
        assertEquals(1L, record.getUserId());
        assertNotNull(record.getCreateTime());
        verify(userMapper).addUserBalance(1L, -20);
    }

    @Test
    void 购买章节扣减余额影响行数为0时抛异常() {
        when(userMapper.selectMany(any())).thenReturn(List.of(userWithBalance(100L)));
        when(userMapper.addUserBalance(anyLong(), anyInt())).thenReturn(0);
        UserBuyRecord record = new UserBuyRecord();
        record.setBuyAmount(20);

        assertThrows(BusinessException.class, () -> service.buyBookIndex(1L, record));
    }

    @Test
    void 统计查询委托SelectStatistic() {
        when(userMapper.selectStatistic(any())).thenReturn(5);
        assertEquals(5, service.queryBuyMember(1L, new Date(), new Date()));
        assertEquals(5, service.queryBuyCount(1L, new Date(), new Date()));
        assertEquals(5, service.queryBuyAccount(1L, new Date(), new Date()));
        assertEquals(5, service.queryBuyTotalMember(List.of(1L), new Date(), new Date()));
        verify(userMapper, times(4)).selectStatistic(any());
    }

    @Test
    void 校验昵称委托统计查询() {
        when(userMapper.selectStatistic(any())).thenReturn(1);
        assertTrue(service.checkNickName("昵称"));
        verify(userMapper).selectStatistic(any());
    }
}
