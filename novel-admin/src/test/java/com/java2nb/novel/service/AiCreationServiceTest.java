package com.java2nb.novel.service;

import com.java2nb.novel.entity.AiChapterPlan;
import com.java2nb.novel.entity.AiCreationTask;
import com.java2nb.novel.mapper.AdminAiCreationCmdMapper;
import com.java2nb.novel.mapper.AdminAiCreationQueryMapper;
import com.java2nb.novel.vo.AdminAiPlanVO;
import com.java2nb.novel.vo.AdminAiPrefVO;
import com.java2nb.novel.vo.AdminAiTaskVO;
import io.github.xxyopen.model.page.PageBean;
import io.github.xxyopen.web.exception.BusinessException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.InOrder;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

/**
 * AiCreationService 单元测试：AI 方案/章节规划/任务/偏好的查询与人工干预。
 */
class AiCreationServiceTest {

    private AdminAiCreationQueryMapper queryMapper;
    private AdminAiCreationCmdMapper cmdMapper;
    private AiCreationService service;

    @BeforeEach
    void setUp() {
        queryMapper = mock(AdminAiCreationQueryMapper.class);
        cmdMapper = mock(AdminAiCreationCmdMapper.class);
        service = new AiCreationService(queryMapper, cmdMapper);
    }

    @Test
    void 方案列表应包装分页结果() {
        AdminAiPlanVO vo = new AdminAiPlanVO();
        when(queryMapper.listPlans("关键字", (byte) 1)).thenReturn(List.of(vo));

        PageBean<AdminAiPlanVO> page = service.planList("关键字", (byte) 1, 2, 20);

        assertNotNull(page);
        assertEquals(List.of(vo), page.getList());
        verify(queryMapper).listPlans("关键字", (byte) 1);
    }

    @Test
    void 删除方案应按任务章节规划方案顺序级联删除() {
        service.planRemove(5L);

        InOrder inOrder = inOrder(cmdMapper);
        inOrder.verify(cmdMapper).deleteTasksByPlan(5L);
        inOrder.verify(cmdMapper).deleteChapterPlansByPlan(5L);
        inOrder.verify(cmdMapper).deletePlan(5L);
    }

    @Test
    void 章节规划列表与删除应委托Mapper() {
        when(queryMapper.listChapterPlans(9L, (byte) 0)).thenReturn(List.of(new AiChapterPlan()));
        assertNotNull(service.chapterPlanList(9L, (byte) 0, 1, 10));
        service.chapterPlanRemove(7L);
        verify(cmdMapper).deleteChapterPlan(7L);
    }

    @Test
    void 任务列表应包装分页结果() {
        when(queryMapper.listTasks(null, null, null)).thenReturn(List.of(new AdminAiTaskVO()));
        assertNotNull(service.taskList(null, null, null, 1, 10));
        verify(queryMapper).listTasks(null, null, null);
    }

    @Test
    void 强制终止成功应调用failStuckTask() {
        when(cmdMapper.failStuckTask(3L, "后台管理员手动终止")).thenReturn(1);
        service.taskFailStuck(3L);
        verify(cmdMapper).failStuckTask(3L, "后台管理员手动终止");
    }

    @Test
    void 任务已非执行中时强制终止应抛业务异常() {
        when(cmdMapper.failStuckTask(3L, "后台管理员手动终止")).thenReturn(0);
        BusinessException ex = assertThrows(BusinessException.class, () -> service.taskFailStuck(3L));
        assertEquals("任务已不在执行中状态，无需终止", ex.getResultCode().getMsg());
    }

    @Test
    void 删除任务时任务不存在或执行中应拒绝() {
        when(queryMapper.getTask(1L)).thenReturn(null);
        BusinessException missing = assertThrows(BusinessException.class, () -> service.taskRemove(1L));
        assertEquals("任务不存在", missing.getResultCode().getMsg());

        AiCreationTask running = new AiCreationTask();
        running.setStatus((byte) 0);
        when(queryMapper.getTask(2L)).thenReturn(running);
        BusinessException busy = assertThrows(BusinessException.class, () -> service.taskRemove(2L));
        assertEquals("任务执行中，请先终止后再删除", busy.getResultCode().getMsg());
        verify(cmdMapper, never()).deleteTask(anyLong());
    }

    @Test
    void 非执行中任务可删除() {
        AiCreationTask done = new AiCreationTask();
        done.setStatus((byte) 2);
        when(queryMapper.getTask(2L)).thenReturn(done);
        service.taskRemove(2L);
        verify(cmdMapper).deleteTask(2L);
    }

    @Test
    void 偏好列表与删除应委托Mapper() {
        when(queryMapper.listPrefs(null)).thenReturn(List.of(new AdminAiPrefVO()));
        assertNotNull(service.prefList(null, 1, 10));
        service.prefRemove(8L);
        verify(cmdMapper).deletePref(8L);
    }
}
