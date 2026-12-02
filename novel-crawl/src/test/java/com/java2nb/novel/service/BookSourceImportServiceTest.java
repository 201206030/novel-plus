package com.java2nb.novel.service;

import com.java2nb.novel.core.enums.ResponseStatus;
import com.java2nb.novel.entity.CrawlSource;
import com.java2nb.novel.mapper.CrawlSourceMapper;
import com.java2nb.novel.vo.BookSourceImportConfirmVO;
import io.github.xxyopen.web.exception.BusinessException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

/**
 * BookSourceImportService 单元测试：书源预览的入参校验与批量导入的逐条跳过/入库规则。
 */
class BookSourceImportServiceTest {

    private CrawlSourceMapper crawlSourceMapper;
    private BookSourceImportService service;

    @BeforeEach
    void setUp() {
        crawlSourceMapper = mock(CrawlSourceMapper.class);
        service = new BookSourceImportService(crawlSourceMapper);
    }

    private BookSourceImportConfirmVO item(String name, String rule, boolean hasExplore, String sourceType) {
        BookSourceImportConfirmVO vo = new BookSourceImportConfirmVO();
        vo.setSourceName(name);
        vo.setCrawlRule(rule);
        vo.setHasExploreOptions(hasExplore);
        vo.setSourceType(sourceType);
        return vo;
    }

    private String validRule() {
        return "{\"bookDetailUrl\":\"https://a.com/book/{id}.html\","
            + "\"contentPatten\":\"<div id=\\\"content\\\">(.*?)</div>\","
            + "\"indexIdPatten\":\"<a href=\\\"/(\\\\d+).html\\\">\"}";
    }

    @Test
    void 不支持的规则类型直接拒绝() {
        BusinessException ex = assertThrows(BusinessException.class,
            () -> service.preview("[]", "UNKNOWN"));
        assertEquals(ResponseStatus.RULE_SOURCE_TYPE_UNSUPPORTED.getCode(), ex.getResultCode().getCode());
    }

    @Test
    void 空书源内容拒绝预览() {
        BusinessException ex = assertThrows(BusinessException.class, () -> service.preview("  ", null));
        assertEquals(ResponseStatus.BOOK_SOURCE_EMPTY.getCode(), ex.getResultCode().getCode());
    }

    @Test
    void 无法解析的书源内容拒绝预览() {
        BusinessException ex = assertThrows(BusinessException.class, () -> service.preview("not-json", "YUEDU3"));
        assertEquals(ResponseStatus.BOOK_SOURCE_PARSE_FAIL.getCode(), ex.getResultCode().getCode());
    }

    @Test
    void 空列表确认导入返回空汇总() {
        BookSourceImportService.ImportSummary summary = service.confirm(new ArrayList<>());

        assertEquals(0, summary.getSuccessCount());
        assertTrue(summary.getSkipItems().isEmpty());
        verifyNoInteractions(crawlSourceMapper);
    }

    @Test
    void 名称或规则为空时跳过() {
        BookSourceImportService.ImportSummary summary = service.confirm(List.of(
            item("", validRule(), false, "YUEDU3"),
            item("书源A", "", false, "YUEDU3")));

        assertEquals(0, summary.getSuccessCount());
        assertEquals(2, summary.getSkipItems().size());
        assertTrue(summary.getSkipItems().get(0).getReason().contains("名称或规则为空"));
        assertTrue(summary.getSkipItems().get(0).getSourceName().contains("未命名"));
    }

    @Test
    void 规则JSON非法时跳过() {
        BookSourceImportService.ImportSummary summary = service.confirm(List.of(
            item("书源A", "{bad json", false, "YUEDU3")));

        assertEquals(1, summary.getSkipItems().size());
        assertEquals("采集规则JSON非法", summary.getSkipItems().get(0).getReason());
    }

    @Test
    void 规则缺少必填字段时跳过() {
        BookSourceImportService.ImportSummary summary = service.confirm(List.of(
            item("书源A", "{\"bookDetailUrl\":\"https://a.com\"}", false, "YUEDU3")));

        assertEquals(1, summary.getSkipItems().size());
        assertEquals("采集规则缺少必填字段", summary.getSkipItems().get(0).getReason());
    }

    @Test
    void 有发现分类但未做映射时跳过() {
        BookSourceImportService.ImportSummary summary = service.confirm(List.of(
            item("书源A", validRule(), true, "YUEDU3")));

        assertEquals(1, summary.getSkipItems().size());
        assertEquals("未选择分类映射", summary.getSkipItems().get(0).getReason());
    }

    @Test
    void 批次内同名只导入第一条() {
        when(crawlSourceMapper.count(any(org.mybatis.dynamic.sql.select.CountDSLCompleter.class))).thenReturn(0L);

        BookSourceImportService.ImportSummary summary = service.confirm(List.of(
            item("书源A", validRule(), false, "YUEDU3"),
            item("书源A", validRule(), false, "YUEDU3")));

        assertEquals(1, summary.getSuccessCount());
        assertEquals("本次导入内名称重复", summary.getSkipItems().get(0).getReason());
        verify(crawlSourceMapper, times(1)).insertSelective(any());
    }

    @Test
    void 与库内同名书源时跳过() {
        when(crawlSourceMapper.count(any(org.mybatis.dynamic.sql.select.CountDSLCompleter.class))).thenReturn(1L);

        BookSourceImportService.ImportSummary summary = service.confirm(List.of(
            item("书源A", validRule(), false, "YUEDU3")));

        assertEquals(0, summary.getSuccessCount());
        assertEquals("已存在同名爬虫源", summary.getSkipItems().get(0).getReason());
        verify(crawlSourceMapper, never()).insertSelective(any());
    }

    @Test
    void 合法书源默认停用入库并记录来源() {
        when(crawlSourceMapper.count(any(org.mybatis.dynamic.sql.select.CountDSLCompleter.class))).thenReturn(0L);

        BookSourceImportService.ImportSummary summary = service.confirm(List.of(
            item("书源A", validRule(), false, "YUEDU3")));

        assertEquals(1, summary.getSuccessCount());
        assertEquals("书源A", summary.getSuccessNames().get(0));

        ArgumentCaptor<CrawlSource> captor = ArgumentCaptor.forClass(CrawlSource.class);
        verify(crawlSourceMapper).insertSelective(captor.capture());
        CrawlSource saved = captor.getValue();
        assertEquals("书源A", saved.getSourceName());
        assertEquals("阅读3.0", saved.getSourceFrom());
        assertEquals((byte) 0, saved.getSourceStatus());
        assertNotNull(saved.getCreateTime());
        assertNotNull(saved.getUpdateTime());
    }

    @Test
    void 未知来源类型按类型码入库() {
        when(crawlSourceMapper.count(any(org.mybatis.dynamic.sql.select.CountDSLCompleter.class))).thenReturn(0L);

        service.confirm(List.of(item("书源A", validRule(), false, "OTHER")));

        ArgumentCaptor<CrawlSource> captor = ArgumentCaptor.forClass(CrawlSource.class);
        verify(crawlSourceMapper).insertSelective(captor.capture());
        assertEquals("OTHER", captor.getValue().getSourceFrom());
    }
}
