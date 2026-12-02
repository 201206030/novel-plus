package com.java2nb.novel.utils;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * Constants 常量值测试
 */
class ConstantsTest {

    @Test
    void 常量应保持约定值() {
        assertEquals("/localPic/", Constants.LOCAL_PIC_PREFIX);
        assertEquals("小说精品屋", Constants.DEFAULT_SOURCE_FROM);
        assertEquals(100L, Constants.VISIT_COUNT_DEFAULT);
        assertEquals(1500, Constants.INVALID_HTML_LENGTH);
        assertEquals(3, Constants.HTTP_FAIL_RETRY_COUNT);
        assertEquals("UTF-8", Constants.CRAWL_DEFAULT_CHARSET);
        assertEquals(50, Constants.MAX_INDEX_PAGE);
        assertEquals(20, Constants.MAX_CONTENT_PAGE);
    }
}
