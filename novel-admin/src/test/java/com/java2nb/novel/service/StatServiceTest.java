package com.java2nb.novel.service;

import com.java2nb.novel.mapper.AdminStatMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

/**
 * StatService 单元测试：趋势日期轴补齐、统计项表名白名单、数值统一 Integer 化。
 */
class StatServiceTest {

    private AdminStatMapper mapper;
    private StatService service;

    @BeforeEach
    void setUp() {
        mapper = mock(AdminStatMapper.class);
        service = new StatService(mapper);
    }

    @SuppressWarnings("unchecked")
    @Test
    void 趋势应按天数生成完整日期轴并补0() {
        when(mapper.dailyCount(anyString(), anyString())).thenReturn(List.of(Map.of(
                "d", LocalDate.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd")), "cnt", 5)));

        Map<String, Object> result = service.trend("7");

        List<String> dates = (List<String>) result.get("dates");
        assertEquals(7, dates.size());
        assertEquals(LocalDate.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd")), dates.get(6));
        for (String key : List.of("book", "user", "order")) {
            List<Object> series = (List<Object>) result.get(key);
            assertEquals(7, series.size());
            assertEquals(5, series.get(6), key + " 今日计数应为 5");
            assertEquals(0, series.get(0), key + " 缺失日期应补 0");
        }
        verify(mapper).dailyCount(eq("book"), anyString());
        verify(mapper).dailyCount(eq("user"), anyString());
        verify(mapper).dailyCount(eq("order_pay"), anyString());
    }

    @SuppressWarnings("unchecked")
    @Test
    void 非法天数应回退30天() {
        when(mapper.dailyCount(anyString(), anyString())).thenReturn(List.of());
        for (String bad : java.util.Arrays.asList(null, "abc", "3", "100", "  ")) {
            @SuppressWarnings("unchecked")
            Map<String, Object> result = service.trend(bad);
            assertEquals(30, ((List<String>) result.get("dates")).size(), "天数=" + bad);
        }
    }

    @SuppressWarnings("unchecked")
    @Test
    void 扩展统计应组装充值趋势分类分布热门作品与渠道() {
        when(mapper.payDaily(anyString())).thenReturn(List.of(Map.of(
                "d", LocalDate.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd")),
                "amount", 1234L, "cnt", 2)));
        when(mapper.categoryDist()).thenReturn(List.of(Map.of("name", "玄幻", "value", 8)));
        when(mapper.hotBooks(10)).thenReturn(List.of(Map.of(
                "bookName", "某书", "authorName", "某作者", "visits", 999L)));
        when(mapper.channelDist()).thenReturn(List.of(Map.of(
                "name", "微信", "value", 3, "amount", 100L)));

        Map<String, Object> result = service.extra("7");
        Map<String, Object> pay = (Map<String, Object>) result.get("pay");
        List<Object> amounts = (List<Object>) pay.get("amount");
        assertEquals(1234, amounts.get(6));
        assertEquals(0, amounts.get(0));
        List<Map<String, Object>> categories = (List<Map<String, Object>>) result.get("categories");
        assertEquals("玄幻", categories.get(0).get("name"));
        assertEquals(8, categories.get(0).get("value"));
        List<Map<String, Object>> books = (List<Map<String, Object>>) result.get("hotBooks");
        assertEquals("某书", books.get(0).get("name"));
        assertEquals(999, books.get(0).get("visits"));
        List<Map<String, Object>> channels = (List<Map<String, Object>>) result.get("channels");
        assertEquals(100, channels.get(0).get("amount"));
        verify(mapper).hotBooks(10);
    }

    @Test
    void 概览应映射总数今日新增与支付统计() {
        when(mapper.countAll("book")).thenReturn(100L);
        when(mapper.countToday(eq("book"), anyString())).thenReturn(3L);
        when(mapper.countAll("user")).thenReturn(50L);
        when(mapper.countToday(eq("user"), anyString())).thenReturn(2L);
        when(mapper.payStat(anyString())).thenReturn(Map.of(
                "amount", 888L, "todayAmount", 66L, "payCount", 30L, "todayCount", 4L));

        Map<String, Object> result = service.overview();

        assertEquals(100L, result.get("bookCount"));
        assertEquals(3L, result.get("bookToday"));
        assertEquals(50L, result.get("userCount"));
        assertEquals(2L, result.get("userToday"));
        assertEquals(888L, result.get("payAmount"));
        assertEquals(66L, result.get("payAmountToday"));
        assertEquals(30L, result.get("payCount"));
        assertEquals(4L, result.get("payCountToday"));
    }

    @Test
    void 趋势与扩展统计的字符串数字应可正常转换() {
        when(mapper.dailyCount(anyString(), anyString())).thenReturn(List.of(Map.of("d",
                LocalDate.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd")), "cnt", "12")));
        @SuppressWarnings("unchecked")
        Map<String, Object> result = service.trend("7");
        @SuppressWarnings("unchecked")
        List<Object> series = (List<Object>) result.get("book");
        assertEquals(12, series.get(6));
    }
}
