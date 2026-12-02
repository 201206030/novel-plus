package com.java2nb.novel.service.impl;

import com.java2nb.novel.core.cache.CacheKey;
import com.java2nb.novel.core.cache.CacheService;
import com.java2nb.novel.entity.FriendLink;
import com.java2nb.novel.mapper.FriendLinkMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

/**
 * FriendLinkServiceImpl 集成测试：验证 Service 与 Mapper/CacheService 的协作
 * （缓存命中直接用缓存、未命中回源 DB 并回填、异常传播）。
 */
class FriendLinkServiceImplIntegrationTest {

    private FriendLinkMapper mapper;
    private CacheService cacheService;
    private FriendLinkServiceImpl service;

    @BeforeEach
    void setUp() {
        mapper = mock(FriendLinkMapper.class);
        cacheService = mock(CacheService.class);
        service = new FriendLinkServiceImpl(mapper, cacheService);
    }

    private FriendLink link(String name) {
        FriendLink l = new FriendLink();
        l.setLinkName(name);
        l.setLinkUrl("https://" + name + ".com");
        return l;
    }

    @Test
    void cacheHit_shouldReturnCachedWithoutQueryingDatabase() {
        List<FriendLink> cached = List.of(link("缓存站"));
        when(cacheService.getList(CacheKey.INDEX_LINK_KEY, FriendLink.class)).thenReturn(cached);

        List<FriendLink> result = service.listIndexLink();

        assertEquals(cached, result);
        verify(cacheService).getList(CacheKey.INDEX_LINK_KEY, FriendLink.class);
        verifyNoInteractions(mapper);
        verify(cacheService, never()).setObject(anyString(), any(), anyLong());
    }

    @Test
    void cacheMiss_shouldLoadFromDatabaseAndBackfillCache() {
        when(cacheService.getList(CacheKey.INDEX_LINK_KEY, FriendLink.class)).thenReturn(List.of());
        // 真实 Mapper 的 selectMany 返回 DB 数据
        List<FriendLink> fromDb = List.of(link("DB站A"), link("DB站B"));
        when(mapper.selectMany(any())).thenReturn(fromDb);

        List<FriendLink> result = service.listIndexLink();

        assertEquals(2, result.size());
        assertEquals("DB站A", result.get(0).getLinkName());
        verify(mapper).selectMany(any());
        ArgumentCaptor<Object> valueCaptor = ArgumentCaptor.forClass(Object.class);
        ArgumentCaptor<Long> ttlCaptor = ArgumentCaptor.forClass(Long.class);
        verify(cacheService).setObject(eq(CacheKey.INDEX_LINK_KEY), valueCaptor.capture(), ttlCaptor.capture());
        assertEquals(fromDb, valueCaptor.getValue());
        assertEquals(60L * 60 * 24, ttlCaptor.getValue());
    }

    @Test
    void cacheNull_shouldLoadFromDatabase() {
        when(cacheService.getList(CacheKey.INDEX_LINK_KEY, FriendLink.class)).thenReturn(null);
        when(mapper.selectMany(any())).thenReturn(List.of(link("回源站")));

        List<FriendLink> result = service.listIndexLink();

        assertEquals(1, result.size());
        assertEquals("回源站", result.get(0).getLinkName());
        verify(mapper).selectMany(any());
    }

    @Test
    void databaseException_shouldPropagateAndNotBackfillCache() {
        when(cacheService.getList(CacheKey.INDEX_LINK_KEY, FriendLink.class)).thenReturn(List.of());
        when(mapper.selectMany(any())).thenThrow(new RuntimeException("db down"));

        assertThrows(RuntimeException.class, () -> service.listIndexLink());
        verify(cacheService, never()).setObject(anyString(), any(), anyLong());
    }

    @Test
    void emptyDatabaseResult_shouldStillBackfillCache() {
        when(cacheService.getList(CacheKey.INDEX_LINK_KEY, FriendLink.class)).thenReturn(List.of());
        when(mapper.selectMany(any())).thenReturn(List.of());

        List<FriendLink> result = service.listIndexLink();

        assertTrue(result.isEmpty());
        verify(cacheService).setObject(eq(CacheKey.INDEX_LINK_KEY), eq(List.of()), anyLong());
    }
}
