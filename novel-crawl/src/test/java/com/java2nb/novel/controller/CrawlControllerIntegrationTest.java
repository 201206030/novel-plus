package com.java2nb.novel.controller;

import com.java2nb.novel.core.cache.CacheKey;
import com.java2nb.novel.core.cache.CacheService;
import com.java2nb.novel.core.utils.HttpUtil;
import com.java2nb.novel.entity.BookCategory;
import com.java2nb.novel.entity.CrawlSingleTask;
import com.java2nb.novel.entity.CrawlSource;
import com.java2nb.novel.service.AiRuleService;
import com.java2nb.novel.service.BookService;
import com.java2nb.novel.service.CrawlService;
import io.github.xxyopen.model.page.PageBean;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.MockedStatic;
import org.springframework.http.converter.json.MappingJackson2HttpMessageConverter;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * CrawlController 集成测试：MockMvc 验证参数绑定、默认值、业务调用与规则测试逻辑。
 */
class CrawlControllerIntegrationTest {

    private CrawlService crawlService;
    private BookService bookService;
    private CacheService cacheService;
    private AiRuleService aiRuleService;
    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        crawlService = mock(CrawlService.class);
        bookService = mock(BookService.class);
        cacheService = mock(CacheService.class);
        aiRuleService = mock(AiRuleService.class);
        mockMvc = MockMvcBuilders.standaloneSetup(
                new CrawlController(crawlService, bookService, cacheService, aiRuleService))
            .setMessageConverters(new MappingJackson2HttpMessageConverter())
            .build();
    }

    @Test
    void addCrawlSource应绑定表单参数() throws Exception {
        mockMvc.perform(post("/crawl/addCrawlSource")
                .param("sourceName", "测试源")
                .param("sourceFrom", "自定义来源")
                .param("sourceStatus", "1"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.code").value(200));

        ArgumentCaptor<CrawlSource> captor = ArgumentCaptor.forClass(CrawlSource.class);
        verify(crawlService).addCrawlSource(captor.capture());
        assertEquals("测试源", captor.getValue().getSourceName());
        assertEquals("自定义来源", captor.getValue().getSourceFrom());
        assertEquals((byte) 1, captor.getValue().getSourceStatus());
    }

    @Test
    void listCrawlByPage应使用默认参数() throws Exception {
        when(crawlService.listCrawlByPage(1, 10)).thenReturn(new PageBean<>(1, 10, 0, List.of()));

        mockMvc.perform(get("/crawl/listCrawlByPage"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.code").value(200));

        verify(crawlService).listCrawlByPage(1, 10);
    }

    @Test
    void listCrawlByPage应绑定显式参数() throws Exception {
        when(crawlService.listCrawlByPage(3, 20)).thenReturn(new PageBean<>(3, 20, 0, List.of()));

        mockMvc.perform(get("/crawl/listCrawlByPage").param("curr", "3").param("limit", "20"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.code").value(200));

        verify(crawlService).listCrawlByPage(3, 20);
    }

    @Test
    void getCrawlSource应绑定路径变量() throws Exception {
        CrawlSource source = new CrawlSource();
        source.setId(7);
        source.setSourceName("目标源");
        when(crawlService.getCrawlSource(7)).thenReturn(source);

        mockMvc.perform(get("/crawl/getCrawlSource/7"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.data.sourceName").value("目标源"));

        verify(crawlService).getCrawlSource(7);
    }

    @Test
    void listBookCategory应返回全部分类() throws Exception {
        BookCategory category = new BookCategory();
        category.setId(1);
        category.setName("玄幻");
        when(bookService.queryAllCategory()).thenReturn(List.of(category));

        mockMvc.perform(get("/crawl/listBookCategory"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.data[0].name").value("玄幻"));

        verify(bookService).queryAllCategory();
    }

    @Test
    void openOrCloseCrawl应绑定参数() throws Exception {
        mockMvc.perform(post("/crawl/openOrCloseCrawl").param("sourceId", "8").param("sourceStatus", "0"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.code").value(200));

        verify(crawlService).openOrCloseCrawl(8, (byte) 0);
    }

    @Test
    void delCrawlSource应绑定路径变量() throws Exception {
        mockMvc.perform(delete("/crawl/delCrawlSource/9"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.code").value(200));

        verify(crawlService).delCrawlSource(9);
    }

    @Test
    void addCrawlSingleTask应绑定参数() throws Exception {
        mockMvc.perform(post("/crawl/addCrawlSingleTask")
                .param("bookName", "书名").param("authorName", "作者"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.code").value(200));

        ArgumentCaptor<CrawlSingleTask> captor = ArgumentCaptor.forClass(CrawlSingleTask.class);
        verify(crawlService).addCrawlSingleTask(captor.capture());
        assertEquals("书名", captor.getValue().getBookName());
        assertEquals("作者", captor.getValue().getAuthorName());
    }

    @Test
    void listCrawlSingleTaskByPage应使用默认参数() throws Exception {
        when(crawlService.listCrawlSingleTaskByPage(1, 10))
            .thenReturn(new PageBean<>(1, 10, 0, List.of()));

        mockMvc.perform(get("/crawl/listCrawlSingleTaskByPage"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.code").value(200));

        verify(crawlService).listCrawlSingleTaskByPage(1, 10);
    }

    @Test
    void delCrawlSingleTask与进度查询应绑定Long路径变量() throws Exception {
        when(crawlService.getTaskProgress(11L)).thenReturn(3);

        mockMvc.perform(delete("/crawl/delCrawlSingleTask/11"))
            .andExpect(status().isOk());
        mockMvc.perform(get("/crawl/getTaskProgress/11"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.data").value(3));

        verify(crawlService).delCrawlSingleTask(11L);
        verify(crawlService).getTaskProgress(11L);
    }

    @Test
    void testParse应缓存命中并提取规则结果() throws Exception {
        String html = "<h1 id=\"name\">书名</h1>";
        String url = "https://example.com/book/1";
        String cacheKey = CacheKey.BOOK_TEST_PARSE + "UTF-8:" + url;
        when(cacheService.get(cacheKey)).thenReturn(html);

        mockMvc.perform(post("/crawl/testParse")
                .param("rule", "#name").param("url", url).param("parseType", "CSS"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.code").value(200))
            .andExpect(jsonPath("$.data['网站编码']").value("UTF-8"))
            .andExpect(jsonPath("$.data['解析方式']").value("CSS"))
            .andExpect(jsonPath("$.data['是否匹配']").value(true))
            .andExpect(jsonPath("$.data['匹配结果']").value("书名"));

        verify(cacheService, times(1)).get(cacheKey);
    }

    @Test
    void testParse缓存未命中应抓取并写缓存() throws Exception {
        String html = "<h1 id=\"name\">书名</h1>";
        String url = "https://example.com/book/2";
        when(cacheService.get(anyString())).thenReturn(null);
        try (MockedStatic<HttpUtil> mocked = mockStatic(HttpUtil.class)) {
            mocked.when(() -> HttpUtil.getByHttpClientWithChrome(url, "UTF-8")).thenReturn(html);

            mockMvc.perform(post("/crawl/testParse")
                    .param("rule", "#name").param("url", url).param("parseType", "CSS"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data['匹配结果']").value("书名"));

            mocked.verify(() -> HttpUtil.getByHttpClientWithChrome(url, "UTF-8"), times(1));
        }
        verify(cacheService).set(anyString(), anyString(), org.mockito.ArgumentMatchers.eq(600L));
    }

    @Test
    void testParse非法编码应返回错误提示() throws Exception {
        mockMvc.perform(post("/crawl/testParse")
                .param("rule", "#name").param("url", "https://x.com").param("charset", "not-a-charset"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.data.msg").value("网站编码无效：not-a-charset"));
    }

    @Test
    void testParse非HTTP地址应返回提示() throws Exception {
        mockMvc.perform(post("/crawl/testParse").param("rule", "x").param("url", "/local"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.data.html").value("url is null"));
    }

    @Test
    void aiGenerateRule应传递URL与真实IP() throws Exception {
        when(aiRuleService.generateRules(any(), any(), any(), any(), any(), any(), any()))
            .thenReturn(Map.of("bookNamePatten", "h1"));

        mockMvc.perform(post("/crawl/aiGenerateRule")
                .param("listUrl", "https://x/list")
                .param("detailUrl", "https://x/detail")
                .param("parseType", "CSS")
                .header("X-Real-IP", "1.2.3.4"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.data.bookNamePatten").value("h1"));

        verify(aiRuleService).generateRules(org.mockito.ArgumentMatchers.eq("https://x/list"),
            org.mockito.ArgumentMatchers.eq("https://x/detail"), any(), any(),
            org.mockito.ArgumentMatchers.eq("CSS"), any(), org.mockito.ArgumentMatchers.eq("1.2.3.4"));
    }
}
