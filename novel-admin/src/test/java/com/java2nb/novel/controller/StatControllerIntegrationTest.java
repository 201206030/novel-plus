package com.java2nb.novel.controller;

import com.java2nb.novel.service.StatService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.converter.json.MappingJackson2HttpMessageConverter;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/**
 * StatController 集成测试：趋势/概览/扩展统计的参数默认值与结果包装。
 */
class StatControllerIntegrationTest {

    private StatService statService;
    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        statService = mock(StatService.class);
        mockMvc = MockMvcBuilders.standaloneSetup(new StatController(statService))
            .setMessageConverters(new MappingJackson2HttpMessageConverter())
            .build();
    }

    private Map<String, Object> sample() {
        Map<String, Object> map = new LinkedHashMap<>();
        map.put("dates", List.of("2026-11-30"));
        return map;
    }

    @Test
    void 趋势默认查询30天() throws Exception {
        when(statService.trend("30")).thenReturn(sample());

        mockMvc.perform(get("/stat/trend"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.code").value(200))
            .andExpect(jsonPath("$.data.dates[0]").value("2026-11-30"));

        verify(statService).trend("30");
    }

    @Test
    void 趋势传入自定义天数() throws Exception {
        when(statService.trend("7")).thenReturn(sample());

        mockMvc.perform(get("/stat/trend").param("days", "7"))
            .andExpect(jsonPath("$.code").value(200));

        verify(statService).trend("7");
    }

    @Test
    void 概览返回统计结果() throws Exception {
        Map<String, Object> map = new LinkedHashMap<>();
        map.put("bookCount", 10);
        when(statService.overview()).thenReturn(map);

        mockMvc.perform(get("/stat/overview"))
            .andExpect(jsonPath("$.data.bookCount").value(10));

        verify(statService).overview();
    }

    @Test
    void 扩展统计默认查询30天() throws Exception {
        when(statService.extra("30")).thenReturn(sample());

        mockMvc.perform(get("/stat/extra"))
            .andExpect(jsonPath("$.code").value(200));

        verify(statService).extra("30");
    }

    @Test
    void 扩展统计传入自定义天数() throws Exception {
        when(statService.extra("90")).thenReturn(sample());

        mockMvc.perform(get("/stat/extra").param("days", "90"))
            .andExpect(jsonPath("$.code").value(200));

        verify(statService).extra("90");
    }

    @Test
    void 服务异常向上抛出() {
        when(statService.overview()).thenThrow(new RuntimeException("db down"));

        assertThrows(RuntimeException.class, () -> new StatController(statService).overview());
    }
}
