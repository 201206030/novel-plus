package com.java2nb.novel.controller;

import com.java2nb.novel.core.enums.ResponseStatus;
import com.java2nb.novel.service.BookSourceImportService;
import com.java2nb.novel.vo.BookSourceImportConfirmVO;
import com.java2nb.novel.vo.BookSourceImportPreviewVO;
import io.github.xxyopen.web.exception.BusinessException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.http.MediaType;
import org.springframework.http.converter.json.MappingJackson2HttpMessageConverter;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.nio.charset.StandardCharsets;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * BookSourceImportController 集成测试：MockMvc 验证参数绑定、文件覆盖、业务错误码与 Service 调用。
 */
class BookSourceImportControllerIntegrationTest {

    private BookSourceImportService service;
    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        service = mock(BookSourceImportService.class);
        mockMvc = MockMvcBuilders.standaloneSetup(new BookSourceImportController(service))
            .setMessageConverters(new MappingJackson2HttpMessageConverter())
            .build();
    }

    @Test
    void preview应传递JSON文本与规则类型() throws Exception {
        String json = "{\"bookSourceName\":\"速读谷\"}";
        BookSourceImportPreviewVO preview = new BookSourceImportPreviewVO();
        preview.setSourceName("速读谷");
        when(service.preview(json, "YUEDU3")).thenReturn(List.of(preview));

        mockMvc.perform(post("/crawl/bookSourceImport/preview")
                .param("bookSourceJson", json)
                .param("sourceType", "YUEDU3"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.code").value(200))
            .andExpect(jsonPath("$.data[0].sourceName").value("速读谷"));

        verify(service).preview(json, "YUEDU3");
    }

    @Test
    void 上传文件应覆盖JSON文本参数() throws Exception {
        String json = "{\"bookSourceName\":\"文件书源\"}";
        MockMultipartFile file = new MockMultipartFile("file", "source.json", MediaType.APPLICATION_JSON_VALUE,
            json.getBytes(StandardCharsets.UTF_8));
        when(service.preview(json, "YUEDU3")).thenReturn(List.of());

        mockMvc.perform(multipart("/crawl/bookSourceImport/preview")
                .file(file)
                .param("bookSourceJson", "被忽略的文本")
                .param("sourceType", "YUEDU3"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.code").value(200));

        verify(service).preview(json, "YUEDU3");
    }

    @Test
    void 业务异常应返回对应错误码() throws Exception {
        when(service.preview(any(), any()))
            .thenThrow(new BusinessException(ResponseStatus.CRAWL_SOURCE_NOT_EXISTS));

        mockMvc.perform(post("/crawl/bookSourceImport/preview").param("bookSourceJson", "bad"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.code").value(ResponseStatus.CRAWL_SOURCE_NOT_EXISTS.getCode()));
    }

    @Test
    void 其他异常应返回规则解析失败错误码() throws Exception {
        when(service.preview(any(), any())).thenThrow(new RuntimeException("boom"));

        mockMvc.perform(post("/crawl/bookSourceImport/preview").param("bookSourceJson", "bad"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.code").value(ResponseStatus.BOOK_SOURCE_PARSE_FAIL.getCode()));
    }

    @Test
    void confirm应绑定JSON数组并回传汇总() throws Exception {
        BookSourceImportService.ImportSummary summary = new BookSourceImportService.ImportSummary();
        summary.addSuccess("速读谷");
        when(service.confirm(anyList())).thenReturn(summary);
        String body = "[{\"sourceName\":\"速读谷\",\"crawlRule\":\"{}\","
            + "\"hasExploreOptions\":true,\"sourceType\":\"YUEDU3\"}]";

        mockMvc.perform(post("/crawl/bookSourceImport/confirm")
                .contentType(MediaType.APPLICATION_JSON)
                .content(body))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.code").value(200))
            .andExpect(jsonPath("$.data.successNames[0]").value("速读谷"));

        @SuppressWarnings("unchecked")
        ArgumentCaptor<List<BookSourceImportConfirmVO>> captor = ArgumentCaptor.forClass(List.class);
        verify(service).confirm(captor.capture());
        BookSourceImportConfirmVO item = captor.getValue().get(0);
        assertEquals("速读谷", item.getSourceName());
        assertEquals("{}", item.getCrawlRule());
        assertEquals(true, item.getHasExploreOptions());
        assertEquals("YUEDU3", item.getSourceType());
    }

    @Test
    void confirm空数组应传递空列表() throws Exception {
        when(service.confirm(anyList())).thenReturn(new BookSourceImportService.ImportSummary());

        mockMvc.perform(post("/crawl/bookSourceImport/confirm")
                .contentType(MediaType.APPLICATION_JSON).content("[]"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.code").value(200));

        @SuppressWarnings("unchecked")
        ArgumentCaptor<List<BookSourceImportConfirmVO>> captor = ArgumentCaptor.forClass(List.class);
        verify(service).confirm(captor.capture());
        assertEquals(0, captor.getValue().size());
    }
}
