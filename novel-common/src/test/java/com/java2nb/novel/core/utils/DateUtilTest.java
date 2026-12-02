package com.java2nb.novel.core.utils;

import org.junit.jupiter.api.Test;

import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Date;

import static org.junit.jupiter.api.Assertions.*;

/**
 * DateUtil 单元测试：日期边界与时间文案。
 */
class DateUtilTest {

    private static Date date(String text) throws ParseException {
        return new SimpleDateFormat(DateUtil.DATE_TIME_PATTERN).parse(text);
    }

    @Test
    void getDateStartTime_shouldResetToMidnight() throws Exception {
        Date start = DateUtil.getDateStartTime(date("2024-05-20 15:30:45"));
        assertEquals("2024-05-20 00:00:00", DateUtil.formatDate(start, DateUtil.DATE_TIME_PATTERN));
    }

    @Test
    void getDateEndTime_shouldResetToEndOfDay() throws Exception {
        Date end = DateUtil.getDateEndTime(date("2024-05-20 15:30:45"));
        assertEquals("2024-05-20 23:59:59", DateUtil.formatDate(end, DateUtil.DATE_TIME_PATTERN));
    }

    @Test
    void startAndEnd_shouldCoverWholeDay() throws Exception {
        Date source = date("2024-05-20 15:30:45");
        assertTrue(DateUtil.getDateStartTime(source).before(DateUtil.getDateEndTime(source)));
        // 开始与结束相差接近 24 小时（秒级格式差 86399 秒）
        long seconds = (DateUtil.getDateEndTime(source).getTime() - DateUtil.getDateStartTime(source).getTime()) / 1000;
        assertEquals(86399, seconds);
    }

    @Test
    void formatDate_shouldUsePattern() throws Exception {
        Date source = date("2024-05-20 15:30:45");
        assertEquals("2024-05-20", DateUtil.formatDate(source, DateUtil.DATE_PATTERN));
        assertEquals("15:30:45", DateUtil.formatDate(source, DateUtil.TIME_PATTERN));
    }

    @Test
    void formatTimeAgo_shouldReturnNullForNull() {
        assertNull(DateUtil.formatTimeAgo(null));
    }

    @Test
    void formatTimeAgo_shouldUseCorrectGranularity() {
        long now = System.currentTimeMillis();
        assertEquals("刚刚", DateUtil.formatTimeAgo(new Date(now - 5_000)));
        assertEquals("5分钟前", DateUtil.formatTimeAgo(new Date(now - 5 * 60_000)));
        assertEquals("2小时前", DateUtil.formatTimeAgo(new Date(now - 2 * 3600_000)));
        assertEquals("3天前", DateUtil.formatTimeAgo(new Date(now - 3 * 86400_000)));
        assertEquals("2个月前", DateUtil.formatTimeAgo(new Date(now - 60L * 86400_000)));
        assertEquals("1年前", DateUtil.formatTimeAgo(new Date(now - 400L * 86400_000)));
    }

    @Test
    void getYesterday_shouldBeOneDayBeforeToday() {
        Calendar today = Calendar.getInstance();
        Calendar expected = Calendar.getInstance();
        expected.add(Calendar.DATE, -1);
        String fmt = DateUtil.DATE_PATTERN;
        assertEquals(DateUtil.formatDate(expected.getTime(), fmt),
            DateUtil.formatDate(DateUtil.getYesterday(), fmt));
        assertTrue(today.getTime().after(DateUtil.getYesterday()));
    }

    @Test
    void lastMonthRange_shouldBeFirstToLastDay() throws Exception {
        Date start = DateUtil.getLastMonthStartTime();
        Date end = DateUtil.getLastMonthEndTime();
        assertEquals("01", DateUtil.formatDate(start, "dd"));
        assertEquals("00:00:00", DateUtil.formatDate(start, DateUtil.TIME_PATTERN));
        assertEquals("23:59:59", DateUtil.formatDate(end, DateUtil.TIME_PATTERN));

        Calendar c = Calendar.getInstance();
        c.add(Calendar.MONTH, -1);
        int lastDay = c.getActualMaximum(Calendar.DAY_OF_MONTH);
        assertEquals(String.valueOf(lastDay), DateUtil.formatDate(end, "dd"));
        assertTrue(start.before(end));
    }
}
