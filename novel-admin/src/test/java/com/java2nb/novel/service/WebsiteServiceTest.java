package com.java2nb.novel.service;

import com.java2nb.novel.core.cache.CacheKey;
import com.java2nb.novel.core.cache.CacheService;
import com.java2nb.novel.entity.BookSetting;
import com.java2nb.novel.entity.FriendLink;
import com.java2nb.novel.entity.WebsiteInfo;
import com.java2nb.novel.mapper.AdminBookSettingQueryMapper;
import com.java2nb.novel.mapper.BookMapper;
import com.java2nb.novel.mapper.BookSettingMapper;
import com.java2nb.novel.mapper.FriendLinkMapper;
import com.java2nb.novel.mapper.WebsiteInfoMapper;
import io.github.xxyopen.web.exception.BusinessException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

/**
 * WebsiteService 单元测试：站点信息必填校验、友情链接缓存、推荐位与选书列表。
 */
class WebsiteServiceTest {

    private WebsiteInfoMapper websiteInfoMapper;
    private FriendLinkMapper friendLinkMapper;
    private BookSettingMapper bookSettingMapper;
    private AdminBookSettingQueryMapper settingQueryMapper;
    private BookMapper bookMapper;
    private CacheService cacheService;
    private WebsiteService service;

    @BeforeEach
    void setUp() {
        websiteInfoMapper = mock(WebsiteInfoMapper.class);
        friendLinkMapper = mock(FriendLinkMapper.class);
        bookSettingMapper = mock(BookSettingMapper.class);
        settingQueryMapper = mock(AdminBookSettingQueryMapper.class);
        bookMapper = mock(BookMapper.class);
        cacheService = mock(CacheService.class);
        service = new WebsiteService(websiteInfoMapper, friendLinkMapper, bookSettingMapper,
                settingQueryMapper, bookMapper, cacheService);
    }

    private WebsiteInfo fullInfo() {
        WebsiteInfo info = new WebsiteInfo();
        info.setId(1L);
        info.setName("站点");
        info.setDomain("example.com");
        info.setKeyword("小说");
        info.setDescription("描述");
        info.setQq("123");
        info.setLogo("logo.png");
        info.setLogoDark("dark.png");
        return info;
    }

    @Test
    void 站点信息不存在时应返回null() {
        when(websiteInfoMapper.selectByPrimaryKey(1L)).thenReturn(Optional.empty());
        assertNull(service.getWebsiteInfo());
    }

    @Test
    void 更新站点信息必须填写全部必填字段() {
        assertEquals("网站信息ID不能为空", assertThrows(BusinessException.class,
                () -> service.updateWebsiteInfo(new WebsiteInfo())).getResultCode().getMsg());

        WebsiteInfo noName = fullInfo();
        noName.setName("");
        assertEquals("网站名称不能为空", assertThrows(BusinessException.class,
                () -> service.updateWebsiteInfo(noName)).getResultCode().getMsg());

        WebsiteInfo noLogo = fullInfo();
        noLogo.setLogoDark(null);
        assertEquals("LOGO(深色)不能为空", assertThrows(BusinessException.class,
                () -> service.updateWebsiteInfo(noLogo)).getResultCode().getMsg());
        verifyNoInteractions(websiteInfoMapper);
    }

    @Test
    void 合法站点信息应可更新并保留选填APP下载地址() {
        WebsiteInfo info = fullInfo();
        info.setAppDownUrl("");
        service.updateWebsiteInfo(info);
        assertNotNull(info.getUpdateTime());
        verify(websiteInfoMapper).updateByPrimaryKeySelective(info);
    }

    @Test
    void 友情链接增删改应失效首页链接缓存() {
        when(friendLinkMapper.select(any())).thenReturn(List.of(new FriendLink()));
        assertNotNull(service.friendLinkList(null, 1, 10));

        FriendLink link = new FriendLink();
        service.friendLinkSave(link);
        assertNotNull(link.getCreateTime());
        assertNotNull(link.getUpdateTime());
        verify(cacheService).del(CacheKey.INDEX_LINK_KEY);

        service.friendLinkUpdate(link);
        assertNotNull(link.getUpdateTime());
        verify(friendLinkMapper).updateByPrimaryKeySelective(link);

        service.friendLinkRemove(3);
        verify(friendLinkMapper).deleteByPrimaryKey(3);
        verify(cacheService, times(3)).del(CacheKey.INDEX_LINK_KEY);
    }

    @Test
    void 友情链接详情不存在应抛业务异常() {
        when(friendLinkMapper.selectByPrimaryKey(9)).thenReturn(Optional.empty());
        assertEquals("友情链接不存在", assertThrows(BusinessException.class,
                () -> service.friendLinkGet(9)).getResultCode().getMsg());
    }

    @Test
    void 推荐列表查询与详情应委托Mapper() {
        when(settingQueryMapper.listAll((byte) 1)).thenReturn(List.of());
        assertNotNull(service.settingList((byte) 1, 1, 10));
        BookSetting setting = new BookSetting();
        when(bookSettingMapper.selectByPrimaryKey(5L)).thenReturn(Optional.of(setting));
        assertSame(setting, service.settingGet(5L));
    }

    @Test
    void 推荐类型修改时应强制保留原类型并失效缓存() {
        BookSetting exist = new BookSetting();
        exist.setType((byte) 2);
        when(bookSettingMapper.selectByPrimaryKey(5L)).thenReturn(Optional.of(exist));
        BookSetting update = new BookSetting();
        update.setId(5L);
        update.setType((byte) 9);

        service.settingUpdate(update);

        assertEquals((byte) 2, update.getType());
        assertNotNull(update.getUpdateTime());
        verify(bookSettingMapper).updateByPrimaryKeySelective(update);
        verify(cacheService).del(CacheKey.INDEX_BOOK_SETTINGS_KEY);
    }

    @Test
    void 推荐新增与删除均被拒绝() {
        assertEquals("小说推荐不支持新增，请在推荐位内调整书籍和排序", assertThrows(BusinessException.class,
                () -> service.settingSave(new BookSetting())).getResultCode().getMsg());
        assertEquals("小说推荐不支持删除", assertThrows(BusinessException.class,
                () -> service.settingRemove(1L)).getResultCode().getMsg());
        assertEquals("小说推荐不支持删除", assertThrows(BusinessException.class,
                () -> service.settingBatchRemove("1,2")).getResultCode().getMsg());
    }

    @Test
    void 推荐选书列表应只查上架小说() {
        when(bookMapper.select(any())).thenReturn(List.of());
        assertNotNull(service.simpleBookList(null));
        verify(bookMapper).select(any());
    }
}
