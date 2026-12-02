package com.java2nb.novel.controller;

import com.java2nb.novel.core.bean.UserDetails;
import com.java2nb.novel.core.utils.JwtTokenUtil;
import com.java2nb.novel.entity.AiCreationPlan;
import com.java2nb.novel.entity.AiCreationTask;
import com.java2nb.novel.entity.Author;
import com.java2nb.novel.entity.Book;
import com.java2nb.novel.service.AiAssistantService;
import com.java2nb.novel.service.AuthorService;
import com.java2nb.novel.vo.AiPlanProgressVO;
import io.github.xxyopen.web.exception.BusinessException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.http.converter.json.MappingJackson2HttpMessageConverter;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/**
 * AiAssistantController 集成测试：13 个作者后台 AI 创作端点的参数绑定、Service 调用与身份校验。
 */
class AiAssistantControllerIntegrationTest {

    private static final String TOKEN = "test-token";
    private static final Long USER_ID = 1001L;
    private static final Long AUTHOR_ID = 2002L;

    private AiAssistantService aiService;
    private AuthorService authorService;
    private JwtTokenUtil jwtTokenUtil;
    private Author author;
    private AiAssistantController controller;
    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        aiService = mock(AiAssistantService.class);
        authorService = mock(AuthorService.class);
        jwtTokenUtil = mock(JwtTokenUtil.class);

        UserDetails user = new UserDetails();
        user.setId(USER_ID);
        user.setUsername("writer");
        user.setNickName("作家");
        when(jwtTokenUtil.getUserDetailsFromToken(TOKEN)).thenReturn(user);

        author = new Author();
        author.setId(AUTHOR_ID);
        author.setPenName("测试笔名");
        author.setStatus((byte) 0);
        when(authorService.queryAuthor(USER_ID)).thenReturn(author);

        controller = new AiAssistantController(aiService, authorService);
        controller.setJwtTokenUtil(jwtTokenUtil);
        mockMvc = MockMvcBuilders.standaloneSetup(controller)
            .setMessageConverters(new MappingJackson2HttpMessageConverter())
            .build();
    }

    private MockHttpServletRequest anonymousRequest() {
        return new MockHttpServletRequest();
    }

    private AiCreationPlan plan(Long id) {
        AiCreationPlan p = new AiCreationPlan();
        p.setId(id);
        return p;
    }

    @Test
    void 初始化方案_无可选参数时返回方案数据() throws Exception {
        when(aiService.initPlan(AUTHOR_ID, null, null)).thenReturn(plan(5L));
        mockMvc.perform(post("/author/aiAssistant/initPlan").header("Authorization", TOKEN))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.code").value(200))
            .andExpect(jsonPath("$.data.id").value(5));
        verify(aiService).initPlan(AUTHOR_ID, null, null);
    }

    @Test
    void 初始化方案_绑定已有小说时传递bookId() throws Exception {
        when(aiService.initPlan(AUTHOR_ID, null, 9L)).thenReturn(plan(6L));
        mockMvc.perform(post("/author/aiAssistant/initPlan")
                .header("Authorization", TOKEN).param("bookId", "9"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.data.id").value(6));
        verify(aiService).initPlan(AUTHOR_ID, null, 9L);
    }

    @Test
    void 保存问答参数_正常路径调用Service() throws Exception {
        mockMvc.perform(post("/author/aiAssistant/saveParams")
                .header("Authorization", TOKEN)
                .param("planId", "3").param("creativeParams", "{\"tone\":\"幽默\"}"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.code").value(200));
        verify(aiService).saveParams(AUTHOR_ID, 3L, "{\"tone\":\"幽默\"}");
    }

    @Test
    void 保存问答参数_缺少必填参数返回400() throws Exception {
        mockMvc.perform(post("/author/aiAssistant/saveParams")
                .header("Authorization", TOKEN).param("planId", "3"))
            .andExpect(status().isBadRequest());
        verify(aiService, never()).saveParams(anyLong(), anyLong(), anyString());
    }

    @Test
    void 提交任务_带章节号返回任务ID() throws Exception {
        when(aiService.startTask(AUTHOR_ID, 3L, (byte) 3, 2)).thenReturn(77L);
        mockMvc.perform(post("/author/aiAssistant/startTask")
                .header("Authorization", TOKEN)
                .param("planId", "3").param("taskType", "3").param("chapterNo", "2"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.code").value(200))
            .andExpect(jsonPath("$.data").value(77));
        verify(aiService).startTask(AUTHOR_ID, 3L, (byte) 3, 2);
    }

    @Test
    void 提交任务_缺少taskType返回400() throws Exception {
        mockMvc.perform(post("/author/aiAssistant/startTask")
                .header("Authorization", TOKEN).param("planId", "3"))
            .andExpect(status().isBadRequest());
        verifyNoInteractions(aiService);
    }

    @Test
    void 查询任务_路径变量绑定() throws Exception {
        AiCreationTask task = new AiCreationTask();
        task.setId(88L);
        when(aiService.getTask(AUTHOR_ID, 88L)).thenReturn(task);
        mockMvc.perform(get("/author/aiAssistant/task/88").header("Authorization", TOKEN))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.data.id").value(88));
        verify(aiService).getTask(AUTHOR_ID, 88L);
    }

    @Test
    void 查询任务_非数字路径变量返回400() throws Exception {
        mockMvc.perform(get("/author/aiAssistant/task/abc").header("Authorization", TOKEN))
            .andExpect(status().isBadRequest());
        verifyNoInteractions(aiService);
    }

    @Test
    void 查询进度_返回进度VO() throws Exception {
        AiPlanProgressVO vo = new AiPlanProgressVO();
        vo.setPlan(plan(3L));
        when(aiService.getProgress(AUTHOR_ID, 3L)).thenReturn(vo);
        mockMvc.perform(get("/author/aiAssistant/progress")
                .header("Authorization", TOKEN).param("planId", "3"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.data.plan.id").value(3));
        verify(aiService).getProgress(AUTHOR_ID, 3L);
    }

    @Test
    void 保存方案草稿_正常路径调用Service() throws Exception {
        mockMvc.perform(post("/author/aiAssistant/savePlanContent")
                .header("Authorization", TOKEN)
                .param("planId", "3").param("planContent", "大纲内容"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.code").value(200));
        verify(aiService).savePlanContent(AUTHOR_ID, 3L, "大纲内容");
    }

    @Test
    void 确认方案_组装Book并传递笔名() throws Exception {
        mockMvc.perform(post("/author/aiAssistant/confirmPlan")
                .header("Authorization", TOKEN)
                .param("planId", "3").param("planContent", "正文方案")
                .param("bookName", "我的小说").param("workDirection", "1")
                .param("catId", "5").param("catName", "玄幻"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.code").value(200));
        ArgumentCaptor<Book> captor = ArgumentCaptor.forClass(Book.class);
        verify(aiService).confirmPlan(eq(AUTHOR_ID), eq("测试笔名"), eq(3L), eq("正文方案"), captor.capture());
        assertEquals("我的小说", captor.getValue().getBookName());
        assertEquals((byte) 1, captor.getValue().getWorkDirection());
        assertEquals(5, captor.getValue().getCatId());
        assertEquals("玄幻", captor.getValue().getCatName());
    }

    @Test
    void 修改章节规划_可选大纲为空时传null() throws Exception {
        mockMvc.perform(post("/author/aiAssistant/updateChapterPlan")
                .header("Authorization", TOKEN)
                .param("planId", "3").param("chapterNo", "1").param("indexName", "第一章"))
            .andExpect(status().isOk());
        verify(aiService).updateChapterPlan(AUTHOR_ID, 3L, 1, "第一章", null);
    }

    @Test
    void 保存章节草稿_正常路径调用Service() throws Exception {
        mockMvc.perform(post("/author/aiAssistant/saveDraft")
                .header("Authorization", TOKEN)
                .param("planId", "3").param("chapterNo", "1").param("content", "草稿正文"))
            .andExpect(status().isOk());
        verify(aiService).saveDraft(AUTHOR_ID, 3L, 1, "草稿正文");
    }

    @Test
    void 保存章节正文_带isVip参数() throws Exception {
        mockMvc.perform(post("/author/aiAssistant/saveChapter")
                .header("Authorization", TOKEN)
                .param("planId", "3").param("chapterNo", "1")
                .param("indexName", "第一章").param("content", "正文").param("isVip", "1"))
            .andExpect(status().isOk());
        verify(aiService).saveChapter(AUTHOR_ID, 3L, 1, "第一章", "正文", (byte) 1);
    }

    @Test
    void 程序化校验_返回问题列表() throws Exception {
        when(aiService.programCheck("正文", 2000)).thenReturn(List.of("字数不足"));
        mockMvc.perform(post("/author/aiAssistant/programCheck")
                .header("Authorization", TOKEN)
                .param("content", "正文").param("targetWords", "2000"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.data[0]").value("字数不足"));
        verify(aiService).programCheck("正文", 2000);
    }

    @Test
    void 查询偏好_返回偏好文本() throws Exception {
        when(aiService.getPref(AUTHOR_ID)).thenReturn("古风");
        mockMvc.perform(get("/author/aiAssistant/pref").header("Authorization", TOKEN))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.data").value("古风"));
        verify(aiService).getPref(AUTHOR_ID);
    }

    @Test
    void 保存偏好_内容为空时调用Service清除() throws Exception {
        mockMvc.perform(post("/author/aiAssistant/savePref").header("Authorization", TOKEN))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.code").value(200));
        verify(aiService).savePref(AUTHOR_ID, null);
    }

    @Test
    void 未登录访问_抛出未登录业务异常() {
        BusinessException ex = assertThrows(BusinessException.class,
            () -> controller.initPlan(null, null, anonymousRequest()));
        assertNotNull(ex);
        verifyNoInteractions(aiService);
    }

    @Test
    void 封禁作者访问_抛出作者状态异常() {
        author.setStatus((byte) 1);
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.addHeader("Authorization", TOKEN);
        BusinessException ex = assertThrows(BusinessException.class,
            () -> controller.progress(1L, request));
        assertNotNull(ex);
        verifyNoInteractions(aiService);
    }

    @Test
    void 作者信息不存在_抛出作者状态异常() {
        when(authorService.queryAuthor(USER_ID)).thenReturn(null);
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.addHeader("Authorization", TOKEN);
        assertThrows(BusinessException.class, () -> controller.getPref(request));
    }
}
