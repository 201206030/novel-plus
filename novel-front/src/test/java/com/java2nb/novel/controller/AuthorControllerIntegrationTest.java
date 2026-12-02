package com.java2nb.novel.controller;

import com.java2nb.novel.core.ai.AiRateLimitProperties;
import com.java2nb.novel.core.ai.AuthorWritingPrompts;
import com.java2nb.novel.core.bean.UserDetails;
import com.java2nb.novel.core.config.AiApiAuthInterceptor;
import com.java2nb.novel.core.converter.DateConverter;
import com.java2nb.novel.core.utils.JwtTokenUtil;
import com.java2nb.novel.entity.Author;
import com.java2nb.novel.entity.AuthorIncomeDetail;
import com.java2nb.novel.entity.Book;
import com.java2nb.novel.entity.BookIndex;
import com.java2nb.novel.service.AuthorDashboardService;
import com.java2nb.novel.service.AuthorService;
import com.java2nb.novel.service.BookService;
import com.java2nb.novel.vo.IncomeRuleVO;
import io.github.xxyopen.model.page.PageBean;
import io.github.xxyopen.web.exception.BusinessException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.format.support.DefaultFormattingConversionService;
import org.springframework.http.converter.json.MappingJackson2HttpMessageConverter;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import reactor.core.publisher.Flux;

import java.util.Date;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/**
 * AuthorController 集成测试：资料/作品/章节/收入/看板/AI 写作等端点。
 */
class AuthorControllerIntegrationTest {

    private static final String TOKEN = "test-token";
    private static final Long USER_ID = 1001L;
    private static final Long AUTHOR_ID = 2002L;

    private AuthorService authorService;
    private BookService bookService;
    private AuthorDashboardService dashboardService;
    private ChatClient chatClient;
    private AuthorWritingPrompts prompts;
    private JwtTokenUtil jwtTokenUtil;
    private Author author;
    private AuthorController controller;
    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        authorService = mock(AuthorService.class);
        bookService = mock(BookService.class);
        dashboardService = mock(AuthorDashboardService.class);
        prompts = mock(AuthorWritingPrompts.class);
        jwtTokenUtil = mock(JwtTokenUtil.class);
        chatClient = mock(ChatClient.class, RETURNS_DEEP_STUBS);

        UserDetails user = new UserDetails();
        user.setId(USER_ID);
        user.setUsername("writer");
        user.setNickName("原 nickname");
        when(jwtTokenUtil.getUserDetailsFromToken(TOKEN)).thenReturn(user);

        author = new Author();
        author.setId(AUTHOR_ID);
        author.setPenName("原笔名");
        author.setStatus((byte) 0);
        when(authorService.queryAuthor(USER_ID)).thenReturn(author);

        when(prompts.build(any(AuthorWritingPrompts.Op.class), anyString(), anyMap()))
            .thenReturn(new AuthorWritingPrompts.WritingPrompt("system", "user"));
        when(chatClient.prompt().system(anyString()).user(anyString()).call().content()).thenReturn("生成正文");
        when(chatClient.prompt().system(anyString()).user(anyString()).stream().content())
            .thenReturn(Flux.just("生成正文"));

        controller = new AuthorController(authorService, bookService, dashboardService, chatClient,
            null, new AiRateLimitProperties(), prompts);
        controller.setJwtTokenUtil(jwtTokenUtil);

        DefaultFormattingConversionService conversionService = new DefaultFormattingConversionService();
        conversionService.addConverter(new DateConverter());
        mockMvc = MockMvcBuilders.standaloneSetup(controller)
            .setMessageConverters(new MappingJackson2HttpMessageConverter())
            .setConversionService(conversionService)
            .build();
    }

    private MockHttpServletRequest loggedIn() {
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.addHeader("Authorization", TOKEN);
        return request;
    }

    @Test
    void 校验笔名_返回存在标志并传递排除ID() throws Exception {
        when(authorService.checkPenName("新笔名", 8L)).thenReturn(true);
        mockMvc.perform(get("/author/checkPenName")
                .param("penName", "新笔名").param("excludeAuthorId", "8"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.data").value(true));
        verify(authorService).checkPenName("新笔名", 8L);
    }

    @Test
    void 查询作者资料_正常返回完整信息() throws Exception {
        when(authorService.queryAuthorAll(USER_ID)).thenReturn(author);
        mockMvc.perform(get("/author/authorInfo").header("Authorization", TOKEN))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.code").value(200))
            .andExpect(jsonPath("$.data.penName").value("原笔名"));
        verify(authorService).queryAuthorAll(USER_ID);
    }

    @Test
    void 查询作者资料_未登录抛出业务异常() {
        assertThrows(BusinessException.class, () -> controller.authorInfo(new MockHttpServletRequest()));
    }

    @Test
    void 更新作者资料_合法输入调用Service() throws Exception {
        when(authorService.checkPenName("新笔名", AUTHOR_ID)).thenReturn(false);
        mockMvc.perform(post("/author/updateAuthorInfo")
                .header("Authorization", TOKEN)
                .param("penName", "新笔名").param("telPhone", "13800138000")
                .param("email", "a@b.com"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.code").value(200));
        ArgumentCaptor<Author> captor = ArgumentCaptor.forClass(Author.class);
        verify(authorService).updateAuthorInfo(eq(USER_ID), captor.capture());
        assertEquals("新笔名", captor.getValue().getPenName());
    }

    @Test
    void 更新作者资料_笔名格式非法抛出业务异常() {
        Author form = new Author();
        form.setPenName("a");
        form.setTelPhone("13800138000");
        form.setEmail("a@b.com");
        assertThrows(BusinessException.class, () -> controller.updateAuthorInfo(form, loggedIn()));
        verify(authorService, never()).updateAuthorInfo(anyLong(), any());
    }

    @Test
    void 更新作者资料_笔名重复抛出业务异常() {
        Author form = new Author();
        form.setPenName("重复笔名");
        form.setTelPhone("13800138000");
        form.setEmail("a@b.com");
        when(authorService.checkPenName("重复笔名", AUTHOR_ID)).thenReturn(true);
        assertThrows(BusinessException.class, () -> controller.updateAuthorInfo(form, loggedIn()));
    }

    @Test
    void 稿费规则_返回规则对象() throws Exception {
        IncomeRuleVO rule = new IncomeRuleVO();
        rule.setShareProportion(java.math.BigDecimal.valueOf(50));
        when(authorService.incomeRule()).thenReturn(rule);
        mockMvc.perform(get("/author/incomeRule"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.data.shareProportion").value(50));
    }

    @Test
    void 收入汇总_默认日期参数可绑定() throws Exception {
        when(authorService.bookIncomeSummary(eq(USER_ID), eq(0L), any(Date.class), any(Date.class)))
            .thenReturn(List.of());
        mockMvc.perform(get("/author/bookIncomeSummary").header("Authorization", TOKEN))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.code").value(200));
        verify(authorService).bookIncomeSummary(eq(USER_ID), eq(0L), any(Date.class), any(Date.class));
    }

    @Test
    void 作品分页_默认分页参数() throws Exception {
        when(bookService.listBookPageByUserId(USER_ID, 1, 10))
            .thenReturn(new PageBean<>(1, 10, 0, List.of()));
        mockMvc.perform(get("/author/listBookByPage").header("Authorization", TOKEN))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.code").value(200));
        verify(bookService).listBookPageByUserId(USER_ID, 1, 10);
    }

    @Test
    void 发布小说_描述换行与空白被转义() throws Exception {
        mockMvc.perform(post("/author/addBook")
                .header("Authorization", TOKEN)
                .param("bookName", "新书").param("bookDesc", "简介\n内容 空格"))
            .andExpect(status().isOk());
        ArgumentCaptor<Book> captor = ArgumentCaptor.forClass(Book.class);
        verify(bookService).addBook(captor.capture(), eq(AUTHOR_ID), eq("原笔名"));
        assertEquals("简介<br>内容&nbsp;空格", captor.getValue().getBookDesc());
    }

    @Test
    void 更新小说状态_绑定bookId与status() throws Exception {
        mockMvc.perform(post("/author/updateBookStatus")
                .header("Authorization", TOKEN).param("bookId", "5").param("status", "0"))
            .andExpect(status().isOk());
        verify(bookService).updateBookStatus(5L, (byte) 0, AUTHOR_ID);
    }

    @Test
    void 完结小说_绑定bookId() throws Exception {
        mockMvc.perform(post("/author/finishBook")
                .header("Authorization", TOKEN).param("bookId", "5"))
            .andExpect(status().isOk());
        verify(bookService).finishBook(5L, AUTHOR_ID);
    }

    @Test
    void 删除章节_路径变量绑定() throws Exception {
        mockMvc.perform(delete("/author/deleteIndex/33").header("Authorization", TOKEN))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.code").value(200));
        verify(bookService).deleteIndex(33L, AUTHOR_ID);
    }

    @Test
    void 发布章节内容_默认立即发布且转义正文() throws Exception {
        mockMvc.perform(post("/author/addBookContent")
                .header("Authorization", TOKEN)
                .param("bookId", "5").param("indexName", "第一章")
                .param("content", "第一行\n第二行 空格").param("isVip", "0"))
            .andExpect(status().isOk());
        ArgumentCaptor<String> content = ArgumentCaptor.forClass(String.class);
        verify(bookService).addBookContent(eq(5L), eq("第一章"), content.capture(), eq((byte) 0),
            eq(AUTHOR_ID), eq((byte) 1), isNull());
        assertEquals("第一行<br>第二行&nbsp;空格", content.getValue());
    }

    @Test
    void 章节分页_默认分页参数() throws Exception {
        when(bookService.queryAuthorIndexPage(5L, AUTHOR_ID, 1, 20))
            .thenReturn(new PageBean<>(1, 20, 0, List.of()));
        mockMvc.perform(get("/author/listIndexByPage")
                .header("Authorization", TOKEN).param("bookId", "5"))
            .andExpect(status().isOk());
        verify(bookService).queryAuthorIndexPage(5L, AUTHOR_ID, 1, 20);
    }

    @Test
    void 立即发布章节_路径变量绑定() throws Exception {
        mockMvc.perform(post("/author/publishIndex/33").header("Authorization", TOKEN))
            .andExpect(status().isOk());
        verify(bookService).publishIndex(33L, AUTHOR_ID);
    }

    @Test
    void 定时发布章节_日期参数绑定() throws Exception {
        mockMvc.perform(post("/author/scheduleIndex")
                .header("Authorization", TOKEN)
                .param("indexId", "33").param("publishTime", "2030-01-01 10:00:00"))
            .andExpect(status().isOk());
        verify(bookService).scheduleIndex(eq(33L), eq(AUTHOR_ID), any(Date.class));
    }

    @Test
    void 章节内容自查_返回字数与问题列表() throws Exception {
        mockMvc.perform(post("/author/checkChapterContent").param("content", "这是一段测试正文。"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.code").value(200))
            .andExpect(jsonPath("$.data.wordCount").exists())
            .andExpect(jsonPath("$.data.problems").exists())
            .andExpect(jsonPath("$.data.tips").exists())
            .andExpect(jsonPath("$.data.sensitiveWords").exists());
    }

    @Test
    void 看板摘要_返回Service结果() throws Exception {
        when(dashboardService.summary(AUTHOR_ID)).thenReturn(Map.of("streakDays", 3));
        mockMvc.perform(get("/author/dashboardSummary").header("Authorization", TOKEN))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.data.streakDays").value(3));
        verify(dashboardService).summary(AUTHOR_ID);
    }

    @Test
    void 看板趋势_默认七天与显式三十天() throws Exception {
        when(dashboardService.trend(AUTHOR_ID, 7)).thenReturn(Map.of("dates", List.of()));
        mockMvc.perform(get("/author/dashboardTrend").header("Authorization", TOKEN))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.code").value(200));
        verify(dashboardService).trend(AUTHOR_ID, 7);

        mockMvc.perform(get("/author/dashboardTrend")
                .header("Authorization", TOKEN).param("days", "30"))
            .andExpect(status().isOk());
        verify(dashboardService).trend(AUTHOR_ID, 30);
    }

    @Test
    void 看板AI解读_流式返回内容() {
        when(dashboardService.buildInsightPrompt(AUTHOR_ID, 7)).thenReturn("提示词");
        List<String> chunks = controller.streamDashboardInsight(7, loggedIn()).collectList().block();
        assertNotNull(chunks);
        assertFalse(chunks.isEmpty());
        verify(dashboardService).buildInsightPrompt(AUTHOR_ID, 7);
    }

    @Test
    void 查询章节内容_反转义HTML占位符() throws Exception {
        when(bookService.queryIndexContent(33L, AUTHOR_ID)).thenReturn("第一行<br>第二行&nbsp;尾");
        mockMvc.perform(get("/author/queryIndexContent/33").header("Authorization", TOKEN))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.data").value("第一行\n第二行 尾"));
        verify(bookService).queryIndexContent(33L, AUTHOR_ID);
    }

    @Test
    void 更新章节内容_转义换行与空白() throws Exception {
        mockMvc.perform(post("/author/updateBookContent")
                .header("Authorization", TOKEN)
                .param("indexId", "33").param("indexName", "第一章")
                .param("content", "第一行\n第二行 空格"))
            .andExpect(status().isOk());
        ArgumentCaptor<String> content = ArgumentCaptor.forClass(String.class);
        verify(bookService).updateBookContent(eq(33L), eq("第一章"), content.capture(), eq(AUTHOR_ID));
        assertEquals("第一行<br>第二行&nbsp;空格", content.getValue());
    }

    @Test
    void 更新封面_绑定bookId与图片地址() throws Exception {
        mockMvc.perform(post("/author/updateBookPic")
                .header("Authorization", TOKEN)
                .param("bookId", "5").param("bookPic", "/pic/a.jpg"))
            .andExpect(status().isOk());
        verify(bookService).updateBookPic(5L, "/pic/a.jpg", AUTHOR_ID);
    }

    @Test
    void 日收入分页_默认日期参数() throws Exception {
        when(authorService.listIncomeDailyByPage(eq(1), eq(10), eq(USER_ID), eq(0L),
            any(Date.class), any(Date.class)))
            .thenReturn(new PageBean<>(1, 10, 0, List.<AuthorIncomeDetail>of()));
        mockMvc.perform(get("/author/listIncomeDailyByPage").header("Authorization", TOKEN))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.code").value(200));
        verify(authorService).listIncomeDailyByPage(eq(1), eq(10), eq(USER_ID), eq(0L),
            any(Date.class), any(Date.class));
    }

    @Test
    void 月收入分页_默认分页参数() throws Exception {
        when(authorService.listIncomeMonthByPage(1, 10, USER_ID, 0L))
            .thenReturn(new PageBean<>(1, 10, 0, List.of()));
        mockMvc.perform(get("/author/listIncomeMonthByPage").header("Authorization", TOKEN))
            .andExpect(status().isOk());
        verify(authorService).listIncomeMonthByPage(1, 10, USER_ID, 0L);
    }

    @Test
    void 查询AI生成图_请求属性携带作者ID() throws Exception {
        when(bookService.queryAiGenPic(5L, AUTHOR_ID)).thenReturn("https://pic/a.png");
        mockMvc.perform(get("/author/queryAiGenPic")
                .header("Authorization", TOKEN)
                .requestAttr(AiApiAuthInterceptor.ATTR_AUTHOR_ID, AUTHOR_ID)
                .param("bookId", "5"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.data").value("https://pic/a.png"));
        verify(bookService).queryAiGenPic(5L, AUTHOR_ID);
    }

    @Test
    void 查询AI生成图_缺少作者属性抛出未登录异常() {
        MockHttpServletRequest request = loggedIn();
        request.addParameter("bookId", "5");
        assertThrows(BusinessException.class, () -> controller.queryAiGenPic(5L, request));
    }

    @Test
    void AI扩写_正常返回清洗后正文() throws Exception {
        mockMvc.perform(post("/author/ai/expand")
                .param("text", "正文").param("ratio", "150"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.data").value("生成正文"));
    }

    @Test
    void AI扩写_非法倍数抛出参数异常() {
        assertThrows(BusinessException.class, () -> controller.expandText("正文", 0.0));
        assertThrows(BusinessException.class, () -> controller.expandText("正文", 999999.0));
    }

    @Test
    void AI缩写_正常返回且零比例被拦截() throws Exception {
        mockMvc.perform(post("/author/ai/condense")
                .param("text", "正文").param("ratio", "50"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.data").value("生成正文"));
        assertThrows(BusinessException.class, () -> controller.condenseText("正文", 0));
    }

    @Test
    void AI续写_正常返回且非法长度被拦截() throws Exception {
        mockMvc.perform(post("/author/ai/continue")
                .param("text", "正文").param("length", "500"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.data").value("生成正文"));
        assertThrows(BusinessException.class, () -> controller.continueText("正文", 0));
    }

    @Test
    void AI润色_正常返回且空白文本被拦截() throws Exception {
        mockMvc.perform(post("/author/ai/polish").param("text", "正文"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.data").value("生成正文"));
        assertThrows(BusinessException.class, () -> controller.polishText("  "));
    }

    @Test
    void 流式扩写_返回正文片段() {
        List<String> chunks = controller.streamExpandText("正文", 150.0).collectList().block();
        assertNotNull(chunks);
        assertFalse(chunks.isEmpty());
        assertThrows(BusinessException.class, () -> controller.streamExpandText("正文", -1.0));
    }

    @Test
    void 流式缩写_返回正文片段() {
        List<String> chunks = controller.streamCondenseText("正文", 50).collectList().block();
        assertNotNull(chunks);
        assertFalse(chunks.isEmpty());
        assertThrows(BusinessException.class, () -> controller.streamCondenseText("正文", 0));
    }

    @Test
    void 流式续写_返回正文片段() {
        List<String> chunks = controller.streamContinueText("正文", 500).collectList().block();
        assertNotNull(chunks);
        assertFalse(chunks.isEmpty());
        assertThrows(BusinessException.class, () -> controller.streamContinueText("正文", 5000));
    }

    @Test
    void 流式润色_返回正文片段() {
        List<String> chunks = controller.streamPolishText("正文").collectList().block();
        assertNotNull(chunks);
        assertFalse(chunks.isEmpty());
        assertThrows(BusinessException.class, () -> controller.streamPolishText(""));
    }

    @Test
    void 作者记录不存在_更新小说状态时触发空指针_记录当前行为() {
        // 疑似 BUG：AuthorController.checkAuthor 未判空，queryAuthor 返回 null 时直接 NPE
        when(authorService.queryAuthor(USER_ID)).thenReturn(null);
        assertThrows(NullPointerException.class,
            () -> controller.updateBookStatus(5L, (byte) 0, loggedIn()));
    }

    @Test
    void 封禁作者_发布章节内容抛出作者状态异常() {
        author.setStatus((byte) 1);
        assertThrows(BusinessException.class,
            () -> controller.addBookContent(5L, "第一章", "正文", (byte) 0, (byte) 1, null, loggedIn()));
    }
}
