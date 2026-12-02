package com.java2nb.novel.service.impl;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.data.redis.core.SetOperations;
import org.springframework.data.redis.core.script.RedisScript;
import org.springframework.data.redis.core.StringRedisTemplate;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

/**
 * LikeServiceImpl 集成测试：验证评论/回复点赞与点踩的 Redis key 规则及 Lua 脚本协作。
 */
class LikeServiceImplIntegrationTest {

    private StringRedisTemplate redisTemplate;
    private SetOperations<String, String> setOperations;
    private LikeServiceImpl service;

    @BeforeEach
    @SuppressWarnings("unchecked")
    void setUp() {
        redisTemplate = mock(StringRedisTemplate.class);
        setOperations = mock(SetOperations.class);
        when(redisTemplate.opsForSet()).thenReturn(setOperations);
        service = new LikeServiceImpl(redisTemplate);
        service.init();
    }

    private void stubExecute(Long result) {
        when(redisTemplate.execute(any(RedisScript.class), anyList(), any())).thenReturn(result);
    }

    @SuppressWarnings("rawtypes")
    private List<String> capturedKeys() {
        ArgumentCaptor<List> captor = ArgumentCaptor.forClass(List.class);
        verify(redisTemplate).execute(any(RedisScript.class), captor.capture(), any());
        return captor.getValue();
    }

    @Test
    void 点赞评论使用评论点赞key并返回脚本结果() {
        stubExecute(3L);

        Long result = service.toggleCommentLike(100L, 7L);

        assertEquals(3L, result);
        assertEquals(List.of("like:comment:100"), capturedKeys());
        verify(redisTemplate).execute(any(RedisScript.class), anyList(), eq("7"));
    }

    @Test
    void 点踩评论使用评论点踩key() {
        stubExecute(2L);

        Long result = service.toggleCommentUnLike(101L, 8L);

        assertEquals(2L, result);
        assertEquals(List.of("unlike:comment:101"), capturedKeys());
    }

    @Test
    void 点赞回复使用回复点赞key() {
        stubExecute(5L);

        Long result = service.toggleReplyLike(200L, 9L);

        assertEquals(5L, result);
        assertEquals(List.of("like:comment:reply:200"), capturedKeys());
    }

    @Test
    void 点踩回复使用回复点踩key() {
        stubExecute(1L);

        Long result = service.toggleReplyUnLike(201L, 10L);

        assertEquals(1L, result);
        assertEquals(List.of("unlike:comment:reply:201"), capturedKeys());
    }

    @Test
    void 查询评论点赞数委托SetOperations() {
        when(setOperations.size("like:comment:100")).thenReturn(4L);

        assertEquals(4L, service.getCommentLikesCount(100L));
        verify(setOperations).size("like:comment:100");
    }

    @Test
    void 查询评论点踩数委托SetOperations() {
        when(setOperations.size("unlike:comment:100")).thenReturn(6L);

        assertEquals(6L, service.getCommentUnLikesCount(100L));
        verify(setOperations).size("unlike:comment:100");
    }

    @Test
    void 查询回复点赞数委托SetOperations() {
        when(setOperations.size("like:comment:reply:200")).thenReturn(8L);

        assertEquals(8L, service.getReplyLikesCount(200L));
        verify(setOperations).size("like:comment:reply:200");
    }

    @Test
    void 查询回复点踩数委托SetOperations() {
        when(setOperations.size("unlike:comment:reply:200")).thenReturn(9L);

        assertEquals(9L, service.getReplyUnLikesCount(200L));
        verify(setOperations).size("unlike:comment:reply:200");
    }
}
