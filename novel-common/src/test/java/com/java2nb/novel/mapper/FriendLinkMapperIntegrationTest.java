package com.java2nb.novel.mapper;

import com.java2nb.novel.entity.FriendLink;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mybatis.spring.boot.test.autoconfigure.MybatisTest;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.ContextConfiguration;

import java.util.Date;
import java.util.List;

import static com.java2nb.novel.mapper.FriendLinkDynamicSqlSupport.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.mybatis.dynamic.sql.SqlBuilder.*;

/**
 * FriendLinkMapper 集成测试：真实 MyBatis + H2，验证排序、条件查询与批量更新。
 */
@MybatisTest
@ContextConfiguration(classes = MybatisTestConfig.class)
@ActiveProfiles("test")
class FriendLinkMapperIntegrationTest {

    @Autowired
    private FriendLinkMapper mapper;

    @BeforeEach
    void cleanUp() {
        mapper.delete(c -> c.where(id, isGreaterThan(0))); // 0 自动装箱为 Integer
    }

    private FriendLink link(int id, String name, byte sort, byte open) {
        FriendLink l = new FriendLink();
        l.setId(id);
        l.setLinkName(name);
        l.setLinkUrl("https://example.com/" + id);
        l.setSort(sort);
        l.setIsOpen(open);
        l.setCreateTime(new Date());
        l.setCreateUserId(1L);
        return l;
    }

    @Test
    void select_shouldOrderBySortDescending() {
        mapper.insert(link(1, "站A", (byte) 5, (byte) 1));
        mapper.insert(link(2, "站B", (byte) 10, (byte) 1));
        mapper.insert(link(3, "站C", (byte) 1, (byte) 1));

        List<FriendLink> list = mapper.select(c -> c.orderBy(sort.descending()));
        assertEquals("站B", list.get(0).getLinkName());
        assertEquals("站C", list.get(2).getLinkName());
    }

    @Test
    void selectOne_shouldFilterByLinkNameAndIsOpen() {
        mapper.insert(link(1, "开源站", (byte) 5, (byte) 1));
        mapper.insert(link(2, "关闭站", (byte) 6, (byte) 0));

        assertTrue(mapper.selectOne(c -> c.where(linkName, isEqualTo("开源站"), and(isOpen, isEqualTo((byte) 1)))).isPresent());
        assertTrue(mapper.selectOne(c -> c.where(linkName, isEqualTo("关闭站"), and(isOpen, isEqualTo((byte) 1)))).isEmpty());
    }

    @Test
    void count_shouldFilterByIsOpen() {
        mapper.insert(link(1, "A", (byte) 5, (byte) 1));
        mapper.insert(link(2, "B", (byte) 6, (byte) 0));
        mapper.insert(link(3, "C", (byte) 7, (byte) 1));

        assertEquals(2, mapper.count(c -> c.where(isOpen, isEqualTo((byte) 1))));
        assertEquals(1, mapper.count(c -> c.where(isOpen, isEqualTo((byte) 0))));
    }

    @Test
    void updateByPrimaryKeySelective_shouldPreserveUnspecifiedFields() {
        mapper.insert(link(1, "原名", (byte) 5, (byte) 1));
        FriendLink patch = new FriendLink();
        patch.setId(1);
        patch.setIsOpen((byte) 0);

        assertEquals(1, mapper.updateByPrimaryKeySelective(patch));
        FriendLink updated = mapper.selectByPrimaryKey(1).orElseThrow();
        assertEquals((byte) 0, updated.getIsOpen());
        assertEquals("原名", updated.getLinkName());
        assertEquals("https://example.com/1", updated.getLinkUrl());
    }

    @Test
    void deleteByPrimaryKey_shouldRemoveOnlyTarget() {
        mapper.insert(link(1, "A", (byte) 5, (byte) 1));
        mapper.insert(link(2, "B", (byte) 6, (byte) 1));

        assertEquals(1, mapper.deleteByPrimaryKey(2));
        assertTrue(mapper.selectByPrimaryKey(1).isPresent());
        assertTrue(mapper.selectByPrimaryKey(2).isEmpty());
    }
}
