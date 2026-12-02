package com.java2nb.novel.mapper;

import com.java2nb.novel.entity.AuthorCode;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mybatis.spring.boot.test.autoconfigure.MybatisTest;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.ContextConfiguration;

import java.util.Date;
import java.util.List;
import java.util.Optional;

import static com.java2nb.novel.mapper.AuthorCodeDynamicSqlSupport.id;
import static com.java2nb.novel.mapper.AuthorCodeDynamicSqlSupport.inviteCode;
import static org.junit.jupiter.api.Assertions.*;
import static org.mybatis.dynamic.sql.SqlBuilder.isEqualTo;
import static org.mybatis.dynamic.sql.SqlBuilder.isGreaterThan;
import static org.mybatis.dynamic.sql.SqlBuilder.isLike;

/**
 * AuthorCodeMapper 集成测试：真实 MyBatis + H2 内存库，验证 Dynamic SQL 映射与 CRUD 往返。
 * 不启动完整 Spring Boot 上下文（避开 ShardingSphere/Redis），只加载 MyBatis 切片。
 */
@MybatisTest
@ContextConfiguration(classes = MybatisTestConfig.class)
@ActiveProfiles("test")
class AuthorCodeMapperIntegrationTest {

    @Autowired
    private AuthorCodeMapper mapper;

    @BeforeEach
    void cleanUp() {
        mapper.delete(c -> c.where(id, isGreaterThan(0L)));
    }

    private AuthorCode code(long id, String invite, byte used) {
        AuthorCode c = new AuthorCode();
        c.setId(id);
        c.setInviteCode(invite);
        c.setValidityTime(new Date());
        c.setIsUse(used);
        c.setCreateTime(new Date());
        c.setCreateUserId(100L);
        return c;
    }

    @Test
    void insertAndSelectByPrimaryKey_shouldRoundTrip() {
        AuthorCode inserted = code(1L, "INV-001", (byte) 0);
        assertEquals(1, mapper.insert(inserted));

        Optional<AuthorCode> found = mapper.selectByPrimaryKey(1L);
        assertTrue(found.isPresent());
        assertEquals("INV-001", found.get().getInviteCode());
        assertEquals((byte) 0, found.get().getIsUse());
        assertEquals(100L, found.get().getCreateUserId());
        assertNotNull(found.get().getValidityTime());
        assertNotNull(found.get().getCreateTime());
    }

    @Test
    void selectOne_shouldFilterByInviteCode() {
        mapper.insert(code(1L, "INV-A", (byte) 0));
        mapper.insert(code(2L, "INV-B", (byte) 1));

        Optional<AuthorCode> found = mapper.selectOne(c ->
            c.where(inviteCode, isEqualTo("INV-B")));
        assertTrue(found.isPresent());
        assertEquals(2L, found.get().getId());

        assertTrue(mapper.selectOne(c -> c.where(inviteCode, isEqualTo("NOT-EXIST"))).isEmpty());
    }

    @Test
    void select_shouldSupportLikeAndOrdering() {
        mapper.insert(code(1L, "CODE-abc", (byte) 0));
        mapper.insert(code(2L, "CODE-xyz", (byte) 0));
        mapper.insert(code(3L, "OTHER", (byte) 0));

        List<AuthorCode> list = mapper.select(c ->
            c.where(inviteCode, isLike("CODE-%"))
             .orderBy(com.java2nb.novel.mapper.AuthorCodeDynamicSqlSupport.id));
        assertEquals(2, list.size());
        assertTrue(list.stream().allMatch(c -> c.getInviteCode().startsWith("CODE-")));
    }

    @Test
    void count_shouldReflectInsertedRows() {
        assertEquals(0, mapper.count(c -> c.where(id, isGreaterThan(0L))));
        mapper.insert(code(1L, "A", (byte) 0));
        mapper.insert(code(2L, "B", (byte) 0));
        assertEquals(2, mapper.count(c -> c.where(id, isGreaterThan(0L))));
    }

    @Test
    void updateByPrimaryKeySelective_shouldChangeOnlyProvidedFields() {
        mapper.insert(code(1L, "OLD", (byte) 0));
        AuthorCode patch = new AuthorCode();
        patch.setId(1L);
        patch.setIsUse((byte) 1);

        assertEquals(1, mapper.updateByPrimaryKeySelective(patch));
        AuthorCode updated = mapper.selectByPrimaryKey(1L).orElseThrow();
        assertEquals((byte) 1, updated.getIsUse());
        assertEquals("OLD", updated.getInviteCode(), "未提供的字段不应被清空");
    }

    @Test
    void deleteByPrimaryKey_shouldRemoveOnlyTargetRow() {
        mapper.insert(code(1L, "A", (byte) 0));
        mapper.insert(code(2L, "B", (byte) 0));

        assertEquals(1, mapper.deleteByPrimaryKey(1L));
        assertTrue(mapper.selectByPrimaryKey(1L).isEmpty());
        assertTrue(mapper.selectByPrimaryKey(2L).isPresent());
    }

    @Test
    void insertMultiple_shouldBatchInsert() {
        List<AuthorCode> batch = List.of(
            code(1L, "B1", (byte) 0),
            code(2L, "B2", (byte) 0),
            code(3L, "B3", (byte) 0));
        assertEquals(3, mapper.insertMultiple(batch));
        assertEquals(3, mapper.count(c -> c.where(id, isGreaterThan(0L))));
    }
}
