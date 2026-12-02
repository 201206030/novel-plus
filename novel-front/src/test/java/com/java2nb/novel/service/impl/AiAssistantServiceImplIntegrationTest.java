package com.java2nb.novel.service.impl;

import com.java2nb.novel.core.enums.ResponseStatus;
import com.java2nb.novel.entity.AiChapterPlan;
import com.java2nb.novel.entity.AiCreationPlan;
import com.java2nb.novel.entity.AiCreationTask;
import com.java2nb.novel.entity.Book;
import com.java2nb.novel.mapper.FrontAiAuthorPrefMapper;
import com.java2nb.novel.mapper.FrontAiChapterPlanMapper;
import com.java2nb.novel.mapper.FrontAiCreationPlanMapper;
import com.java2nb.novel.mapper.FrontAiCreationTaskMapper;
import com.java2nb.novel.service.BookService;
import com.java2nb.novel.vo.AiPlanProgressVO;
import io.github.xxyopen.web.exception.BusinessException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.dao.DuplicateKeyException;

import java.lang.reflect.Field;
import java.util.Date;
import java.util.List;
import java.util.concurrent.RejectedExecutionException;
import java.util.concurrent.ThreadPoolExecutor;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

/**
 * AiAssistantServiceImpl 集成测试：方案归属校验、创作参数规范化、任务前置校验、
 * 重复提交与线程池拒绝、任务超时恢复、启动遗留任务清理。
 */
class AiAssistantServiceImplIntegrationTest {

    private FrontAiCreationPlanMapper planMapper;
    private FrontAiChapterPlanMapper chapterPlanMapper;
    private FrontAiCreationTaskMapper taskMapper;
    private FrontAiAuthorPrefMapper prefMapper;
    private BookService bookService;
    private ThreadPoolExecutor aiTaskExecutor;
    private AiAssistantServiceImpl service;

    @BeforeEach
    void setUp() throws Exception {
        planMapper = mock(FrontAiCreationPlanMapper.class);
        chapterPlanMapper = mock(FrontAiChapterPlanMapper.class);
        taskMapper = mock(FrontAiCreationTaskMapper.class);
        prefMapper = mock(FrontAiAuthorPrefMapper.class);
        bookService = mock(BookService.class);
        aiTaskExecutor = mock(ThreadPoolExecutor.class);

        service = new AiAssistantServiceImpl(planMapper, chapterPlanMapper, taskMapper, prefMapper, bookService,
            mock(ChatClient.class));

        Field f = AiAssistantServiceImpl.class.getDeclaredField("aiTaskExecutor");
        f.setAccessible(true);
        f.set(service, aiTaskExecutor);
    }

    private AiCreationPlan plan(Long id, Long authorId, byte stage) {
        AiCreationPlan p = new AiCreationPlan();
        p.setId(id);
        p.setAuthorId(authorId);
        p.setStage(stage);
        return p;
    }

    private AiCreationTask task(Long id, Long planId, Long authorId, byte status) {
        AiCreationTask t = new AiCreationTask();
        t.setId(id);
        t.setPlanId(planId);
        t.setAuthorId(authorId);
        t.setStatus(status);
        t.setTaskType(AiAssistantServiceImpl.TYPE_CHAPTER);
        t.setChapterNo(1);
        return t;
    }

    // ---------- initPlan ----------

    @Test
    void 按方案ID加载时方案不属于该作者抛出方案不存在() {
        when(planMapper.selectByIdAndAuthor(9L, 1L)).thenReturn(null);

        BusinessException ex = assertThrows(BusinessException.class, () -> service.initPlan(1L, 9L, null));
        assertEquals(ResponseStatus.AI_PLAN_NOT_EXISTS.getCode(), ex.getResultCode().getCode());
    }

    @Test
    void 按小说ID加载时方案归属他人抛出方案不存在() {
        AiCreationPlan other = plan(9L, 2L, AiAssistantServiceImpl.STAGE_QA);
        when(planMapper.selectByBookId(5L)).thenReturn(other);

        BusinessException ex = assertThrows(BusinessException.class, () -> service.initPlan(1L, null, 5L));
        assertEquals(ResponseStatus.AI_PLAN_NOT_EXISTS.getCode(), ex.getResultCode().getCode());
    }

    @Test
    void 按小说ID新建方案时小说不属于该作者抛出方案不存在() {
        when(planMapper.selectByBookId(5L)).thenReturn(null);
        Book book = new Book();
        book.setId(5L);
        book.setAuthorId(2L);
        when(bookService.queryBookDetail(5L)).thenReturn(book);

        assertThrows(BusinessException.class, () -> service.initPlan(1L, null, 5L));
        verify(planMapper, never()).insert(any());
    }

    @Test
    void 按小说ID新建方案绑定小说并置为问答阶段() {
        when(planMapper.selectByBookId(5L)).thenReturn(null);
        Book book = new Book();
        book.setId(5L);
        book.setAuthorId(1L);
        when(bookService.queryBookDetail(5L)).thenReturn(book);

        AiCreationPlan result = service.initPlan(1L, null, 5L);

        assertEquals(1L, result.getAuthorId());
        assertEquals(5L, result.getBookId());
        assertEquals(AiAssistantServiceImpl.STAGE_QA, result.getStage());
        assertEquals(0, result.getOutlineVersion());
        verify(planMapper).insert(result);
    }

    @Test
    void 新建创作复用最近未绑定方案() {
        AiCreationPlan latest = plan(8L, 1L, AiAssistantServiceImpl.STAGE_PLAN_DRAFT);
        when(planMapper.selectLatestUnboundByAuthor(1L)).thenReturn(latest);

        assertSame(latest, service.initPlan(1L, null, null));
        verify(planMapper, never()).insert(any());
    }

    @Test
    void 新建创作无历史方案时创建未绑定方案() {
        when(planMapper.selectLatestUnboundByAuthor(1L)).thenReturn(null);

        AiCreationPlan result = service.initPlan(1L, null, null);

        assertNull(result.getBookId());
        assertEquals(AiAssistantServiceImpl.STAGE_QA, result.getStage());
        verify(planMapper).insert(result);
    }

    // ---------- saveParams ----------

    @Test
    void 创作参数缺必填项时拒绝保存() {
        when(planMapper.selectByIdAndAuthor(9L, 1L)).thenReturn(plan(9L, 1L, AiAssistantServiceImpl.STAGE_QA));

        BusinessException ex = assertThrows(BusinessException.class,
            () -> service.saveParams(1L, 9L, "{\"genre\":\"玄幻\",\"coreIdea\":\"\",\"protagonist\":\"少年\","
                + "\"conflict\":\"灭门\"}"));
        assertEquals(ResponseStatus.AI_PARAMS_INVALID.getCode(), ex.getResultCode().getCode());
        verify(planMapper, never()).update(any());
    }

    @Test
    void 创作参数章节数与字数被限制在合法区间() {
        when(planMapper.selectByIdAndAuthor(9L, 1L)).thenReturn(plan(9L, 1L, AiAssistantServiceImpl.STAGE_QA));

        service.saveParams(1L, 9L, "{\"genre\":\"玄幻\",\"coreIdea\":\"复仇\",\"protagonist\":\"少年\","
            + "\"conflict\":\"灭门\",\"totalChapters\":99999,\"chapterWords\":1}");

        ArgumentCaptor<AiCreationPlan> captor = ArgumentCaptor.forClass(AiCreationPlan.class);
        verify(planMapper).update(captor.capture());
        String params = captor.getValue().getCreativeParams();
        assertTrue(params.contains("\"totalChapters\":1000"), params);
        assertTrue(params.contains("\"chapterWords\":200"), params);
        assertEquals(1L, captor.getValue().getAuthorId());
        assertEquals(9L, captor.getValue().getId());
    }

    @Test
    void 创作参数未填章节数时补默认值() {
        when(planMapper.selectByIdAndAuthor(9L, 1L)).thenReturn(plan(9L, 1L, AiAssistantServiceImpl.STAGE_QA));

        service.saveParams(1L, 9L, "{\"genre\":\"玄幻\",\"coreIdea\":\"复仇\",\"protagonist\":\"少年\","
            + "\"conflict\":\"灭门\"}");

        ArgumentCaptor<AiCreationPlan> captor = ArgumentCaptor.forClass(AiCreationPlan.class);
        verify(planMapper).update(captor.capture());
        assertTrue(captor.getValue().getCreativeParams().contains("\"totalChapters\":60"));
        assertTrue(captor.getValue().getCreativeParams().contains("\"chapterWords\":3000"));
    }

    @Test
    void 创作参数超长时拒绝保存() {
        when(planMapper.selectByIdAndAuthor(9L, 1L)).thenReturn(plan(9L, 1L, AiAssistantServiceImpl.STAGE_QA));
        String big = "长".repeat(9000);
        String json = "{\"genre\":\"玄幻\",\"coreIdea\":\"" + big + "\",\"protagonist\":\"少年\","
            + "\"conflict\":\"灭门\"}";

        assertThrows(BusinessException.class, () -> service.saveParams(1L, 9L, json));
        verify(planMapper, never()).update(any());
    }

    // ---------- startTask ----------

    @Test
    void 任务类型为空时拒绝提交() {
        BusinessException ex = assertThrows(BusinessException.class,
            () -> service.startTask(1L, 9L, null, 1));
        assertEquals(ResponseStatus.AI_PARAMS_INVALID.getCode(), ex.getResultCode().getCode());
    }

    @Test
    void 摘要任务不允许前端直接提交() {
        assertThrows(BusinessException.class,
            () -> service.startTask(1L, 9L, AiAssistantServiceImpl.TYPE_SUMMARY, 1));
        verify(taskMapper, never()).insert(any());
    }

    @Test
    void 未知任务类型被拒绝() {
        assertThrows(BusinessException.class, () -> service.startTask(1L, 9L, (byte) 9, 1));
        verify(taskMapper, never()).insert(any());
    }

    @Test
    void 书名任务缺少创作参数时拒绝() {
        when(planMapper.selectByIdAndAuthor(9L, 1L)).thenReturn(plan(9L, 1L, AiAssistantServiceImpl.STAGE_QA));

        BusinessException ex = assertThrows(BusinessException.class,
            () -> service.startTask(1L, 9L, AiAssistantServiceImpl.TYPE_BOOK_NAME, 1));
        assertEquals(ResponseStatus.AI_PARAMS_INVALID.getCode(), ex.getResultCode().getCode());
    }

    @Test
    void 章节任务未确认方案时拒绝() {
        AiCreationPlan p = plan(9L, 1L, AiAssistantServiceImpl.STAGE_QA);
        p.setCreativeParams("{\"genre\":\"玄幻\"}");
        when(planMapper.selectByIdAndAuthor(9L, 1L)).thenReturn(p);

        BusinessException ex = assertThrows(BusinessException.class,
            () -> service.startTask(1L, 9L, AiAssistantServiceImpl.TYPE_CHAPTER, 1));
        assertEquals(ResponseStatus.AI_PLAN_NOT_CONFIRMED.getCode(), ex.getResultCode().getCode());
    }

    @Test
    void 章节任务章节不在规划中时拒绝() {
        AiCreationPlan p = plan(9L, 1L, AiAssistantServiceImpl.STAGE_PLAN_CONFIRMED);
        p.setPlanContent("{\"chapters\":[]}");
        when(planMapper.selectByIdAndAuthor(9L, 1L)).thenReturn(p);
        when(chapterPlanMapper.selectByPlanAndNo(9L, 1)).thenReturn(null);

        BusinessException ex = assertThrows(BusinessException.class,
            () -> service.startTask(1L, 9L, AiAssistantServiceImpl.TYPE_CHAPTER, 1));
        assertEquals(ResponseStatus.AI_CHAPTER_PLAN_NOT_EXISTS.getCode(), ex.getResultCode().getCode());
    }

    @Test
    void 校验修订任务无草稿时拒绝() {
        AiCreationPlan p = plan(9L, 1L, AiAssistantServiceImpl.STAGE_PLAN_CONFIRMED);
        p.setPlanContent("{\"chapters\":[]}");
        when(planMapper.selectByIdAndAuthor(9L, 1L)).thenReturn(p);
        AiChapterPlan row = new AiChapterPlan();
        row.setId(1L);
        when(chapterPlanMapper.selectByPlanAndNo(9L, 1)).thenReturn(row);
        when(taskMapper.selectLatestSuccess(9L, AiAssistantServiceImpl.TYPE_CHECK_REVISE, 1)).thenReturn(null);
        when(taskMapper.selectLatestSuccess(9L, AiAssistantServiceImpl.TYPE_CHAPTER, 1)).thenReturn(null);

        BusinessException ex = assertThrows(BusinessException.class,
            () -> service.startTask(1L, 9L, AiAssistantServiceImpl.TYPE_CHECK_REVISE, 1));
        assertEquals(ResponseStatus.AI_DRAFT_NOT_EXISTS.getCode(), ex.getResultCode().getCode());
    }

    @Test
    void 重复提交命中唯一索引时返回任务执行中() {
        AiCreationPlan p = plan(9L, 1L, AiAssistantServiceImpl.STAGE_QA);
        p.setCreativeParams("{\"genre\":\"玄幻\"}");
        when(planMapper.selectByIdAndAuthor(9L, 1L)).thenReturn(p);
        doThrow(new DuplicateKeyException("dup")).when(taskMapper).insert(any());

        BusinessException ex = assertThrows(BusinessException.class,
            () -> service.startTask(1L, 9L, AiAssistantServiceImpl.TYPE_BOOK_NAME, 1));
        assertEquals(ResponseStatus.AI_TASK_RUNNING.getCode(), ex.getResultCode().getCode());
    }

    @Test
    void 线程池拒绝时任务置失败并提示稍后重试() {
        AiCreationPlan p = plan(9L, 1L, AiAssistantServiceImpl.STAGE_QA);
        p.setCreativeParams("{\"genre\":\"玄幻\"}");
        when(planMapper.selectByIdAndAuthor(9L, 1L)).thenReturn(p);
        doAnswer(inv -> {
            AiCreationTask t = inv.getArgument(0);
            t.setId(77L);
            return 1;
        }).when(taskMapper).insert(any());
        doThrow(new RejectedExecutionException("full")).when(aiTaskExecutor).execute(any());

        BusinessException ex = assertThrows(BusinessException.class,
            () -> service.startTask(1L, 9L, AiAssistantServiceImpl.TYPE_BOOK_NAME, 1));
        assertEquals(ResponseStatus.AI_GEN_FAILED.getCode(), ex.getResultCode().getCode());
        verify(taskMapper).finish(77L, AiAssistantServiceImpl.TASK_FAILED, null, "服务器繁忙，请稍后重试");
    }

    // ---------- getTask / getProgress ----------

    @Test
    void 查询不属于自己的任务抛出方案不存在() {
        when(taskMapper.selectByIdAndAuthor(9L, 1L)).thenReturn(null);

        BusinessException ex = assertThrows(BusinessException.class, () -> service.getTask(1L, 9L));
        assertEquals(ResponseStatus.AI_PLAN_NOT_EXISTS.getCode(), ex.getResultCode().getCode());
    }

    @Test
    void 执行中任务超时被判定为中断() {
        AiCreationTask stale = task(9L, 5L, 1L, AiAssistantServiceImpl.TASK_RUNNING);
        stale.setUpdateTime(new Date(System.currentTimeMillis() - 13 * 60 * 1000L));
        AiCreationTask failed = task(9L, 5L, 1L, AiAssistantServiceImpl.TASK_FAILED);
        when(taskMapper.selectByIdAndAuthor(9L, 1L)).thenReturn(stale, failed);

        AiCreationTask result = service.getTask(1L, 9L);

        verify(taskMapper).finish(9L, AiAssistantServiceImpl.TASK_FAILED, null, "任务超时或已中断，请重试");
        assertEquals(AiAssistantServiceImpl.TASK_FAILED, result.getStatus());
    }

    @Test
    void 未超时的执行中任务原样返回() {
        AiCreationTask running = task(9L, 5L, 1L, AiAssistantServiceImpl.TASK_RUNNING);
        running.setUpdateTime(new Date());
        when(taskMapper.selectByIdAndAuthor(9L, 1L)).thenReturn(running);

        assertSame(running, service.getTask(1L, 9L));
        verify(taskMapper, never()).finish(anyLong(), anyByte(), any(), any());
    }

    @Test
    void 进度接口清空正文草稿只保留状态摘要() {
        when(planMapper.selectByIdAndAuthor(9L, 1L)).thenReturn(plan(9L, 1L, AiAssistantServiceImpl.STAGE_PLAN_DRAFT));
        when(chapterPlanMapper.listByPlanId(9L)).thenReturn(List.of());
        when(taskMapper.listRunning(9L)).thenReturn(List.of());
        AiCreationTask done = task(1L, 9L, 1L, AiAssistantServiceImpl.TASK_SUCCESS);
        done.setResult("正文内容");
        when(taskMapper.listRecent(9L, 15)).thenReturn(List.of(done));

        AiPlanProgressVO vo = service.getProgress(1L, 9L);

        assertNull(vo.getLatestTasks().get(0).getResult());
        assertEquals(9L, vo.getPlan().getId());
    }

    // ---------- 启动恢复 ----------

    @Test
    void 启动时批量清理遗留执行中任务() {
        when(taskMapper.failAllRunning(anyString())).thenReturn(3);

        service.failStaleRunningTasksOnStartup();

        verify(taskMapper).failAllRunning("服务已重启，任务被中断，请重试");
    }

    @Test
    void 启动清理异常不影响服务启动() {
        when(taskMapper.failAllRunning(anyString())).thenThrow(new RuntimeException("db down"));

        assertDoesNotThrow(() -> service.failStaleRunningTasksOnStartup());
    }
}
