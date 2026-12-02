package com.java2nb.novel.core.utils;

import com.java2nb.novel.entity.BookIndex;
import org.junit.jupiter.api.Test;

import java.util.Date;

import static org.junit.jupiter.api.Assertions.*;

/**
 * IndexStatusUtil 单元测试：章节发布状态与读者可见性判定。
 */
class IndexStatusUtilTest {

    private BookIndex index(Byte status, Date publishTime) {
        BookIndex bookIndex = new BookIndex();
        bookIndex.setStatus(status);
        bookIndex.setPublishTime(publishTime);
        return bookIndex;
    }

    @Test
    void statusConstants_shouldBeStable() {
        assertEquals(0, IndexStatusUtil.STATUS_DRAFT);
        assertEquals(1, IndexStatusUtil.STATUS_PUBLISHED);
        assertEquals(2, IndexStatusUtil.STATUS_SCHEDULED);
    }

    @Test
    void isReaderVisible_shouldReturnFalseForNull() {
        assertFalse(IndexStatusUtil.isReaderVisible(null));
    }

    @Test
    void isReaderVisible_shouldTreatNullStatusAsPublished() {
        assertTrue(IndexStatusUtil.isReaderVisible(index(null, null)));
    }

    @Test
    void isReaderVisible_shouldShowPublishedChapter() {
        assertTrue(IndexStatusUtil.isReaderVisible(index(IndexStatusUtil.STATUS_PUBLISHED, null)));
    }

    @Test
    void isReaderVisible_shouldHideDraftChapter() {
        assertFalse(IndexStatusUtil.isReaderVisible(index(IndexStatusUtil.STATUS_DRAFT, null)));
        assertFalse(IndexStatusUtil.isReaderVisible(index(IndexStatusUtil.STATUS_DRAFT, new Date(0))));
    }

    @Test
    void isReaderVisible_shouldHideScheduledChapterWithoutPublishTime() {
        assertFalse(IndexStatusUtil.isReaderVisible(index(IndexStatusUtil.STATUS_SCHEDULED, null)));
    }

    @Test
    void isReaderVisible_shouldHideScheduledChapterInFuture() {
        Date future = new Date(System.currentTimeMillis() + 3600_000);
        assertFalse(IndexStatusUtil.isReaderVisible(index(IndexStatusUtil.STATUS_SCHEDULED, future)));
    }

    @Test
    void isReaderVisible_shouldShowScheduledChapterWhenTimeArrived() {
        Date past = new Date(System.currentTimeMillis() - 60_000);
        assertTrue(IndexStatusUtil.isReaderVisible(index(IndexStatusUtil.STATUS_SCHEDULED, past)));
        // 恰好此刻也应可见（!after(now)）
        assertTrue(IndexStatusUtil.isReaderVisible(index(IndexStatusUtil.STATUS_SCHEDULED, new Date())));
    }

    @Test
    void isReaderVisible_shouldHideUnknownStatus() {
        assertFalse(IndexStatusUtil.isReaderVisible(index((byte) 99, new Date(0))));
    }
}
