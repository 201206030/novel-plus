package com.java2nb.novel.core.schedule;

import com.java2nb.novel.core.cache.CacheKey;
import com.java2nb.novel.core.cache.CacheService;
import com.java2nb.novel.entity.Book;
import com.java2nb.novel.mapper.BookMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.api.io.TempDir;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.mybatis.dynamic.sql.select.render.SelectStatementProvider;
import org.springframework.test.util.ReflectionTestUtils;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Collections;
import java.util.Date;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * 生产环境网站地图生成任务单元测试。
 *
 * <p>覆盖：非 file: 前缀直接跳过、站点根地址为空时跳过、正常生成 sitemap.xml、
 * 无最新章节时间的书籍被过滤、写文件异常被吞掉不抛出。</p>
 */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class SitemapGenScheduleTest {

    @Mock
    private BookMapper bookMapper;

    @Mock
    private CacheService cacheService;

    private SitemapGenSchedule schedule;

    @TempDir
    Path tempDir;

    @BeforeEach
    void setUp() {
        schedule = new SitemapGenSchedule(bookMapper, cacheService);
    }

    private Book book(Long id, Date createTime, Date lastIndexUpdateTime) {
        Book book = new Book();
        book.setId(id);
        book.setCreateTime(createTime);
        book.setLastIndexUpdateTime(lastIndexUpdateTime);
        return book;
    }

    @Test
    @DisplayName("静态资源目录非 file: 前缀时不生成文件也不读缓存")
    void statisticsSkipWhenNotFilePrefix() {
        ReflectionTestUtils.setField(schedule, "webRootDir", "classpath:/static/");

        schedule.statistics();

        verify(cacheService, never()).get(any());
        verify(bookMapper, never()).selectMany(any(SelectStatementProvider.class));
    }

    @Test
    @DisplayName("站点根地址为空时直接返回，不写文件")
    void statisticsSkipWhenRootUrlBlank() {
        ReflectionTestUtils.setField(schedule, "webRootDir", "file:" + tempDir + "/");
        when(cacheService.get(CacheKey.WEB_SITE_ROOT_URL)).thenReturn("   ");

        schedule.statistics();

        assertThat(tempDir.resolve("sitemap.xml")).doesNotExist();
        verify(bookMapper, never()).selectMany(any(SelectStatementProvider.class));
    }

    @Test
    @DisplayName("正常生成 sitemap.xml，跳过无最新章节时间的书籍")
    void statisticsGenerateSitemap() throws IOException {
        ReflectionTestUtils.setField(schedule, "webRootDir", "file:" + tempDir + "/");
        when(cacheService.get(CacheKey.WEB_SITE_ROOT_URL)).thenReturn("http://novel.example.com");

        Date createTime = new Date();
        Date lastIndexUpdateTime = new Date();
        when(bookMapper.selectMany(any(SelectStatementProvider.class)))
            .thenReturn(List.of(
                book(1L, createTime, lastIndexUpdateTime),
                book(2L, createTime, null)
            ))
            .thenReturn(Collections.emptyList());

        schedule.statistics();

        String content = Files.readString(tempDir.resolve("sitemap.xml"), StandardCharsets.UTF_8);
        assertThat(content).startsWith("<?xml version=\"1.0\" encoding=\"UTF-8\"?>");
        assertThat(content).contains("<urlset>");
        assertThat(content).endsWith("</urlset>\n");
        assertThat(content).contains("<loc>http://novel.example.com/book/1.html</loc>");
        assertThat(content).doesNotContain("/book/2.html");
        assertThat(content).contains("<changefreq>daily</changefreq>");
        assertThat(content).contains("<priority>0.8</priority>");
        // 首页返回满 100 条需继续查询，这里第二页为空即结束
        verify(bookMapper, times(2)).selectMany(any(SelectStatementProvider.class));
    }

    @Test
    @DisplayName("首页无数据时仍写出空的 urlset 文件")
    void statisticsGenerateEmptySitemap() throws IOException {
        ReflectionTestUtils.setField(schedule, "webRootDir", "file:" + tempDir + "/");
        when(cacheService.get(CacheKey.WEB_SITE_ROOT_URL)).thenReturn("http://novel.example.com");
        when(bookMapper.selectMany(any(SelectStatementProvider.class)))
            .thenReturn(Collections.emptyList());

        schedule.statistics();

        String content = Files.readString(tempDir.resolve("sitemap.xml"), StandardCharsets.UTF_8);
        assertThat(content).contains("<urlset>");
        assertThat(content).doesNotContain("<url>");
        verify(bookMapper).selectMany(any(SelectStatementProvider.class));
    }

    @Test
    @DisplayName("目标目录不存在导致写文件失败时异常被吞掉，不向外抛出")
    void statisticsSwallowWriteException() {
        ReflectionTestUtils.setField(schedule, "webRootDir", "file:" + tempDir.resolve("not-exists") + "/");
        when(cacheService.get(CacheKey.WEB_SITE_ROOT_URL)).thenReturn("http://novel.example.com");

        schedule.statistics();

        assertThat(tempDir.resolve("not-exists")).doesNotExist();
    }

    @Test
    @DisplayName("查询异常被捕获，方法正常返回")
    void statisticsSwallowQueryException() {
        ReflectionTestUtils.setField(schedule, "webRootDir", "file:" + tempDir + "/");
        when(cacheService.get(CacheKey.WEB_SITE_ROOT_URL)).thenReturn("http://novel.example.com");
        when(bookMapper.selectMany(any(SelectStatementProvider.class)))
            .thenThrow(new RuntimeException("db down"));

        schedule.statistics();

        assertThat(tempDir.resolve("sitemap.xml")).exists();
    }
}
