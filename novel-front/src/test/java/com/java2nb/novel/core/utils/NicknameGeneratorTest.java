package com.java2nb.novel.core.utils;

import org.junit.jupiter.api.Test;

import java.util.HashSet;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

/**
 * NicknameGenerator 单元测试：生成格式与随机性。
 */
class NicknameGeneratorTest {

    @Test
    void generate_shouldMatchExpectedPattern() {
        String nickname = NicknameGenerator.generate();
        // 形容词(2字) + 名词(2字) + 4位数字
        assertTrue(nickname.matches("[\\u4e00-\\u9fa5]{4}\\d{4}"),
            "昵称格式应为 4 个汉字 + 4 位数字，实际: " + nickname);
        assertTrue(nickname.length() == 8);
    }

    @Test
    void generate_shouldProduceVariedResults() {
        Set<String> results = new HashSet<>();
        for (int i = 0; i < 50; i++) {
            results.add(NicknameGenerator.generate());
        }
        assertTrue(results.size() > 1, "批量生成不应全部相同");
    }

    @Test
    void generate_shouldHaveFourDigitSuffixInRange() {
        for (int i = 0; i < 20; i++) {
            String suffix = NicknameGenerator.generate().substring(4);
            int num = Integer.parseInt(suffix);
            assertTrue(num >= 1000 && num <= 9999);
        }
    }
}
