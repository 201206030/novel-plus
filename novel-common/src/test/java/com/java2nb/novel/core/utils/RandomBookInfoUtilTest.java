package com.java2nb.novel.core.utils;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/**
 * RandomBookInfoUtil 单元测试：评分/访问人数换算与分类名映射。
 */
class RandomBookInfoUtilTest {

    // 源码使用 new Random(固定种子).nextLong()，结果完全确定（且为负数，属源码既有行为）
    @Test
    @DisplayName("getVisitCountByScore_按评分区间返回固定结果")
    void getVisitCountByScore_shouldReturnSeededValuePerScoreRange() {
        // 疑似 BUG：nextLong() 可能为负，加基数后仍为负数；这里记录源码当前实际行为
        assertEquals(-8533983719787839278L, RandomBookInfoUtil.getVisitCountByScore(10.0f));
        assertEquals(-2141912560879608632L, RandomBookInfoUtil.getVisitCountByScore(9.0f));
        assertEquals(-5346144739450823145L, RandomBookInfoUtil.getVisitCountByScore(8.0f));
        assertEquals(-5128016860359238632L, RandomBookInfoUtil.getVisitCountByScore(7.0f));
        assertEquals(-5128016860359238732L, RandomBookInfoUtil.getVisitCountByScore(6.0f));
        assertEquals(-5128016860359238732L, RandomBookInfoUtil.getVisitCountByScore(0.0f));
    }

    @Test
    @DisplayName("getVisitCountByScore_评分恰为边界值时落入下一区间")
    void getVisitCountByScore_shouldUseStrictGreaterThanBoundaries() {
        // 9.0 不满足 score > 9，落到 > 8 分支
        assertEquals(RandomBookInfoUtil.getVisitCountByScore(9.0f),
            RandomBookInfoUtil.getVisitCountByScore(8.5f));
        // 6.0 不满足 score > 6，落到 else 分支
        assertEquals(RandomBookInfoUtil.getVisitCountByScore(6.0f),
            RandomBookInfoUtil.getVisitCountByScore(-1.0f));
    }

    @Test
    @DisplayName("getScoreByVisitCount_按访问人数区间计算评分")
    void getScoreByVisitCount_shouldComputeScoreByRange() {
        assertEquals(8.9f, RandomBookInfoUtil.getScoreByVisitCount(100001L), 0.0001f);
        // 整数除法：(10001 / 10000) * 0.1f
        assertEquals(8.1f, RandomBookInfoUtil.getScoreByVisitCount(10001L), 0.0001f);
        assertEquals(7.1f, RandomBookInfoUtil.getScoreByVisitCount(1001L), 0.0001f);
        assertEquals(6.1f, RandomBookInfoUtil.getScoreByVisitCount(101L), 0.0001f);
        assertEquals(6.0f, RandomBookInfoUtil.getScoreByVisitCount(100L), 0.0001f);
    }

    @Test
    @DisplayName("getScoreByVisitCount_边界值采用严格大于且评分为9分封顶")
    void getScoreByVisitCount_shouldUseStrictBoundaries() {
        // 100000 不满足 > 100000，落入 > 10000 分支：8.0 + (100000/10000)*0.1 = 9.0
        assertEquals(9.0f, RandomBookInfoUtil.getScoreByVisitCount(100000L), 0.0001f);
        assertEquals(8.9f, RandomBookInfoUtil.getScoreByVisitCount(100001L), 0.0001f);
        assertEquals(6.0f, RandomBookInfoUtil.getScoreByVisitCount(-1L), 0.0001f);
    }

    @Test
    @DisplayName("getCatNameById_映射1至9类并返回其他兜底")
    void getCatNameById_shouldMapKnownIdsAndFallback() {
        assertEquals("玄幻奇幻", RandomBookInfoUtil.getCatNameById(1));
        assertEquals("武侠仙侠", RandomBookInfoUtil.getCatNameById(2));
        assertEquals("都市言情", RandomBookInfoUtil.getCatNameById(3));
        assertEquals("历史军事", RandomBookInfoUtil.getCatNameById(4));
        assertEquals("科幻灵异", RandomBookInfoUtil.getCatNameById(5));
        assertEquals("网游竞技", RandomBookInfoUtil.getCatNameById(6));
        assertEquals("女生频道", RandomBookInfoUtil.getCatNameById(7));
        assertEquals("轻小说", RandomBookInfoUtil.getCatNameById(8));
        assertEquals("漫画", RandomBookInfoUtil.getCatNameById(9));
        assertEquals("其他", RandomBookInfoUtil.getCatNameById(0));
        assertEquals("其他", RandomBookInfoUtil.getCatNameById(10));
        assertEquals("其他", RandomBookInfoUtil.getCatNameById(-1));
    }
}
