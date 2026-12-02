package com.java2nb.novel.controller.page;

import com.java2nb.novel.core.ai.AiRateLimitProperties;
import com.java2nb.novel.core.bean.UserDetails;
import com.java2nb.novel.core.cache.CacheKey;
import com.java2nb.novel.core.cache.CacheService;
import com.java2nb.novel.core.utils.JwtTokenUtil;
import com.java2nb.novel.core.utils.SpringUtil;
import com.java2nb.novel.core.utils.ThreadLocalUtil;
import com.java2nb.novel.entity.News;
import com.java2nb.novel.service.AuthorService;
import com.java2nb.novel.service.BookContentService;
import com.java2nb.novel.service.BookService;
import com.java2nb.novel.service.NewsService;
import com.java2nb.novel.service.UserService;
import com.java2nb.novel.vo.BookSettingVO;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.context.ApplicationContext;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.lang.reflect.Field;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.Executors;
import java.util.concurrent.ThreadPoolExecutor;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/**
 * PageController 集成测试：页面路由到视图名的映射、作者专区登录/作者身份守卫、
 * 首页并行装载数据并缓存站点根地址。
 */
class PageControllerIntegrationTest {

    private BookService bookService;
    private NewsService newsService;
    private AuthorService authorService;
    private UserService userService;
    private CacheService cacheService;
    private JwtTokenUtil jwtTokenUtil;
    private ThreadPoolExecutor executor;
    private MockMvc mockMvc;

    @BeforeEach
    void setUp() throws Exception {
        bookService = mock(BookService.class);
        newsService = mock(NewsService.class);
        authorService = mock(AuthorService.class);
        userService = mock(UserService.class);
        cacheService = mock(CacheService.class);
        jwtTokenUtil = mock(JwtTokenUtil.class);
        executor = (ThreadPoolExecutor) Executors.newFixedThreadPool(2);

        Map<String, BookContentService> contentServiceMap = new HashMap<>();

        PageController controller = new PageController(bookService, newsService, authorService, userService,
            executor, contentServiceMap, cacheService, mock(AiRateLimitProperties.class));
        controller.setJwtTokenUtil(jwtTokenUtil);

        // ThreadLocalUtil.getTemplateDir 依赖 SpringUtil 取 CacheService，这里注入最小上下文
        ApplicationContext ctx = mock(ApplicationContext.class);
        when(ctx.getBean(CacheService.class)).thenReturn(cacheService);
        when(cacheService.get(anyString())).thenReturn(null);
        Field f = SpringUtil.class.getDeclaredField("applicationContext");
        f.setAccessible(true);
        f.set(null, ctx);

        ThreadLocalUtil.setTemplateDir("green/");

        mockMvc = MockMvcBuilders.standaloneSetup(controller).build();
    }

    @AfterEach
    void tearDown() throws Exception {
        executor.shutdownNow();
        Field f = SpringUtil.class.getDeclaredField("applicationContext");
        f.setAccessible(true);
        f.set(null, null);
        ThreadLocalUtil.setTemplateDir(null);
    }

    private String viewName(MvcResult result) {
        return result.getModelAndView() == null ? null : result.getModelAndView().getViewName();
    }

    // ---------- 页面路由映射 ----------

    @Test
    void 一级页面直接返回同名视图() throws Exception {
        MvcResult r = mockMvc.perform(get("/about.html")).andExpect(status().isOk()).andReturn();
        assertEquals("about", viewName(r));
    }

    @Test
    void 二级页面拼接模块与视图名() throws Exception {
        MvcResult r = mockMvc.perform(get("/news/list.html")).andExpect(status().isOk()).andReturn();
        assertEquals("news/list", viewName(r));
    }

    @Test
    void 三级页面拼接模块分类与视图名() throws Exception {
        MvcResult r = mockMvc.perform(get("/news/1/detail.html")).andExpect(status().isOk()).andReturn();
        assertEquals("news/1/detail", viewName(r));
    }

    @Test
    void 用户中心页面带模板前缀() throws Exception {
        MvcResult r = mockMvc.perform(get("/user/login.html")).andExpect(status().isOk()).andReturn();
        assertEquals("green/user/login", viewName(r));
    }

    // ---------- 作者专区守卫 ----------

    @Test
    void 未登录访问作者专区跳转登录并带来源地址() throws Exception {
        MvcResult r = mockMvc.perform(get("/author/book_list.html")).andReturn();
        assertEquals("redirect:/user/login.html?originUrl=/author/book_list.html", viewName(r));
        verifyNoInteractions(authorService);
    }

    @Test
    void 已登录但非作者跳转作者注册页() throws Exception {
        UserDetails d = new UserDetails();
        d.setId(1L);
        when(jwtTokenUtil.getUserDetailsFromToken("tk")).thenReturn(d);
        when(authorService.isAuthor(1L)).thenReturn(false);

        MvcResult r = mockMvc.perform(get("/author/book_list.html").header("Authorization", "tk")).andReturn();
        assertEquals("redirect:/author/register.html", viewName(r));
    }

    @Test
    void 作者身份访问作者专区正常渲染() throws Exception {
        UserDetails d = new UserDetails();
        d.setId(1L);
        when(jwtTokenUtil.getUserDetailsFromToken("tk")).thenReturn(d);
        when(authorService.isAuthor(1L)).thenReturn(true);

        MvcResult r = mockMvc.perform(get("/author/book_list.html").header("Authorization", "tk")).andReturn();
        assertEquals("author/book_list", viewName(r));
    }

    // ---------- 首页 ----------

    @Test
    void 首页并行装载书架与新闻并缓存站点根地址() throws Exception {
        Map<String, List<BookSettingVO>> bookMap = new HashMap<>();
        bookMap.put("click", List.of());
        when(bookService.listBookSettingVO()).thenReturn(bookMap);
        when(newsService.listIndexNews()).thenReturn(List.of(new News()));

        MvcResult r = mockMvc.perform(get("/index.html")).andExpect(status().isOk()).andReturn();

        assertEquals("green/index", viewName(r));
        Map<String, Object> model = r.getModelAndView().getModel();
        assertSame(bookMap, model.get("bookMap"));
        assertEquals(1, ((List<?>) model.get("newsList")).size());
        verify(cacheService).set(CacheKey.WEB_SITE_ROOT_URL, "http://localhost");
    }

    @Test
    void 根路径同样渲染首页() throws Exception {
        when(bookService.listBookSettingVO()).thenReturn(new HashMap<>());
        when(newsService.listIndexNews()).thenReturn(List.of());

        MvcResult r = mockMvc.perform(get("/")).andExpect(status().isOk()).andReturn();
        assertEquals("green/index", viewName(r));
    }
}
