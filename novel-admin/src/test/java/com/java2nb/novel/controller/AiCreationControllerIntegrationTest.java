package com.java2nb.novel.controller;

import com.java2nb.novel.service.AiCreationService;
import io.github.xxyopen.model.page.PageBean;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.converter.json.MappingJackson2HttpMessageConverter;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.util.List;

import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/**
 * AiCreationController 集成测试：AI 创作方案、章节规划、任务与偏好的后台管理。
 */
class AiCreationControllerIntegrationTest {

    private AiCreationService aiCreationService;
    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        aiCreationService = mock(AiCreationService.class);
        mockMvc = MockMvcBuilders.standaloneSetup(new AiCreationController(aiCreationService))
            .setMessageConverters(new MappingJackson2HttpMessageConverter())
            .build();
    }

    @Test
    void 方案列表使用默认分页() throws Exception {
        when(aiCreationService.planList(null, null, 1, 10)).thenReturn(new PageBean<>(1, 10, 0, List.of()));

        mockMvc.perform(get("/ai/plan/list"))
            .andExpect(jsonPath("$.code").value(200));

        verify(aiCreationService).planList(null, null, 1, 10);
    }

    @Test
    void 方案列表按关键字与阶段筛选() throws Exception {
        when(aiCreationService.planList("玄幻", (byte) 2, 1, 10)).thenReturn(new PageBean<>(1, 10, 0, List.of()));

        mockMvc.perform(get("/ai/plan/list").param("keyword", "玄幻").param("stage", "2"))
            .andExpect(jsonPath("$.code").value(200));

        verify(aiCreationService).planList("玄幻", (byte) 2, 1, 10);
    }

    @Test
    void 删除方案() throws Exception {
        mockMvc.perform(post("/ai/plan/remove").param("id", "9"))
            .andExpect(jsonPath("$.code").value(200));

        verify(aiCreationService).planRemove(9L);
    }

    @Test
    void 章节规划列表按方案筛选() throws Exception {
        when(aiCreationService.chapterPlanList(9L, null, 1, 10)).thenReturn(new PageBean<>(1, 10, 0, List.of()));

        mockMvc.perform(get("/ai/chapterPlan/list").param("planId", "9"))
            .andExpect(jsonPath("$.code").value(200));

        verify(aiCreationService).chapterPlanList(9L, null, 1, 10);
    }

    @Test
    void 删除章节规划() throws Exception {
        mockMvc.perform(post("/ai/chapterPlan/remove").param("id", "3"))
            .andExpect(jsonPath("$.code").value(200));

        verify(aiCreationService).chapterPlanRemove(3L);
    }

    @Test
    void 任务列表按方案状态与类型筛选() throws Exception {
        when(aiCreationService.taskList(9L, (byte) 1, (byte) 3, 1, 10))
            .thenReturn(new PageBean<>(1, 10, 0, List.of()));

        mockMvc.perform(get("/ai/task/list").param("planId", "9").param("status", "1").param("taskType", "3"))
            .andExpect(jsonPath("$.code").value(200));

        verify(aiCreationService).taskList(9L, (byte) 1, (byte) 3, 1, 10);
    }

    @Test
    void 强制失败卡住任务与删除任务() throws Exception {
        mockMvc.perform(post("/ai/task/failStuck").param("id", "7")).andExpect(jsonPath("$.code").value(200));
        mockMvc.perform(post("/ai/task/remove").param("id", "7")).andExpect(jsonPath("$.code").value(200));

        verify(aiCreationService).taskFailStuck(7L);
        verify(aiCreationService).taskRemove(7L);
    }

    @Test
    void 偏好列表与删除() throws Exception {
        when(aiCreationService.prefList(null, 1, 10)).thenReturn(new PageBean<>(1, 10, 0, List.of()));

        mockMvc.perform(get("/ai/pref/list")).andExpect(jsonPath("$.code").value(200));
        mockMvc.perform(post("/ai/pref/remove").param("id", "5")).andExpect(jsonPath("$.code").value(200));

        verify(aiCreationService).prefList(null, 1, 10);
        verify(aiCreationService).prefRemove(5L);
    }

    @Test
    void 缺少必填参数返回400() throws Exception {
        mockMvc.perform(get("/ai/chapterPlan/list")).andExpect(status().isBadRequest());

        verifyNoInteractions(aiCreationService);
    }
}
