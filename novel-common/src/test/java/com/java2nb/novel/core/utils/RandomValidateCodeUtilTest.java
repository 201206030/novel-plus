package com.java2nb.novel.core.utils;

import org.junit.jupiter.api.Test;

import java.io.ByteArrayOutputStream;

import static org.junit.jupiter.api.Assertions.*;

/**
 * RandomValidateCodeUtil 单元测试：验证码字符与图片输出。
 */
class RandomValidateCodeUtilTest {

    @Test
    void randomCodeKey_shouldBeStable() {
        assertEquals("randomValidateCodeKey", RandomValidateCodeUtil.RANDOM_CODE_KEY);
    }

    @Test
    void getRandomString_shouldReturnDigitAtGivenIndex() {
        RandomValidateCodeUtil util = new RandomValidateCodeUtil();
        assertEquals("0", util.getRandomString(0));
        assertEquals("9", util.getRandomString(9));
        assertEquals("5", util.getRandomString(5));
    }

    @Test
    void genRandCodeImage_shouldReturnFourDigitsAndWriteJpeg() throws Exception {
        RandomValidateCodeUtil util = new RandomValidateCodeUtil();
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        String code = util.genRandCodeImage(out);

        assertEquals(4, code.length());
        assertTrue(code.matches("\\d{4}"), "验证码应为 4 位数字，实际: " + code);
        assertTrue(out.size() > 0, "应写出 JPEG 图片字节");
        // JPEG 文件头 FF D8 FF
        byte[] bytes = out.toByteArray();
        assertEquals((byte) 0xFF, bytes[0]);
        assertEquals((byte) 0xD8, bytes[1]);
        assertEquals((byte) 0xFF, bytes[2]);
    }
}
