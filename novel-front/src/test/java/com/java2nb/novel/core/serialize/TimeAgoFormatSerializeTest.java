package com.java2nb.novel.core.serialize;

import com.fasterxml.jackson.core.JsonGenerator;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.module.SimpleModule;
import com.java2nb.novel.core.utils.DateUtil;
import org.junit.jupiter.api.Test;

import java.util.Date;

import static org.junit.jupiter.api.Assertions.*;

/**
 * TimeAgoFormatSerialize 单元测试：Date 序列化为相对时间文案。
 */
class TimeAgoFormatSerializeTest {

    private final ObjectMapper mapper = new ObjectMapper();

    {
        SimpleModule module = new SimpleModule();
        module.addSerializer(Date.class, new TimeAgoFormatSerialize());
        mapper.registerModule(module);
    }

    @Test
    void serialize_shouldWriteRelativeTime() throws Exception {
        Date fiveMinutesAgo = new Date(System.currentTimeMillis() - 5 * 60_000);
        String json = mapper.writeValueAsString(fiveMinutesAgo);
        assertEquals("\"5分钟前\"", json);
    }

    @Test
    void serialize_shouldWriteJustNow() throws Exception {
        String json = mapper.writeValueAsString(new Date());
        assertEquals("\"刚刚\"", json);
    }

    @Test
    void serializeNullDate_shouldWriteJsonNull() throws Exception {
        String json = mapper.writeValueAsString(new DateHolder(null));
        assertTrue(json.contains("\"date\":null"));
    }

    @Test
    void serialize_shouldApplyToBeanField() throws Exception {
        Date oneHourAgo = new Date(System.currentTimeMillis() - 60 * 60_000);
        String json = mapper.writeValueAsString(new DateHolder(oneHourAgo));
        assertTrue(json.contains("\"date\":\"1小时前\""), json);
    }

    static class DateHolder {
        public Date date;

        DateHolder(Date date) {
            this.date = date;
        }
    }
}
