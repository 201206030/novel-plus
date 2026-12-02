package com.java2nb.novel.mapper;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mybatis.spring.boot.test.autoconfigure.MybatisTest;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.ApplicationContext;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.ContextConfiguration;

import java.lang.reflect.Proxy;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * 全部 Mapper 接口装配冒烟测试。
 *
 * <p>校验 novel-common 中所有 MyBatis Mapper 接口都能在真实 MyBatis 切片下被扫描注册、
 * 生成可用的 JDK 代理对象（Dynamic SQL 元数据解析无异常）。具体 CRUD 语义由
 * {@link AuthorCodeMapperIntegrationTest}、{@link FriendLinkMapperIntegrationTest}
 * 等单表集成测试覆盖。</p>
 */
@MybatisTest
@ContextConfiguration(classes = MybatisTestConfig.class)
@ActiveProfiles("test")
class AllMappersSmokeTest {

    private static final List<Class<?>> MAPPERS = List.of(
        AuthorCodeMapper.class,
        AuthorMapper.class,
        AuthorIncomeDetailMapper.class,
        AuthorIncomeMapper.class,
        BookAuthorMapper.class,
        BookCategoryMapper.class,
        BookCommentMapper.class,
        BookCommentReplyMapper.class,
        BookContentMapper.class,
        BookIndexMapper.class,
        BookMapper.class,
        BookSettingMapper.class,
        CrawlBatchTaskMapper.class,
        CrawlSingleTaskMapper.class,
        CrawlSourceMapper.class,
        FriendLinkMapper.class,
        NewsCategoryMapper.class,
        NewsMapper.class,
        OrderPayMapper.class,
        UserBookshelfMapper.class,
        UserBuyRecordMapper.class,
        UserFeedbackMapper.class,
        UserMapper.class,
        UserReadHistoryMapper.class,
        WebsiteInfoMapper.class
    );

    @Autowired
    private ApplicationContext applicationContext;

    @Test
    @DisplayName("所有 Mapper 接口均能装配出 MyBatis 动态代理")
    void allMappersAreRegistered() {
        assertThat(MAPPERS).hasSize(25);
        for (Class<?> mapper : MAPPERS) {
            Object bean = applicationContext.getBean(mapper);
            assertThat(bean).as("Mapper %s 未注册", mapper.getSimpleName()).isNotNull();
            assertThat(Proxy.isProxyClass(bean.getClass()))
                .as("Mapper %s 应为动态代理", mapper.getSimpleName())
                .isTrue();
            assertThat(bean).isInstanceOf(mapper);
        }
    }

    @Test
    @DisplayName("每个 Mapper 接口在容器中都有且仅有一个 Bean")
    void eachMapperHasSingleBean() {
        for (Class<?> mapper : MAPPERS) {
            assertThat(applicationContext.getBeanNamesForType(mapper))
                .as("Mapper %s 的 Bean 数量", mapper.getSimpleName())
                .hasSize(1);
        }
    }
}
