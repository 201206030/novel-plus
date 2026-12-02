package com.java2nb.novel.core.config;

import com.java2nb.novel.core.ai.AiRateLimitProperties;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.*;

/**
 * 配置属性 POJO 单元测试：默认值、getter/setter 往返。
 */
class ConfigPojoTest {

    @Test
    void AI限流属性应带合理默认值() {
        AiRateLimitProperties p = new AiRateLimitProperties();
        assertTrue(p.isEnabled());
        assertEquals(20, p.getPerMinute());
        assertEquals(300, p.getPerDay());
        assertEquals(200, p.getGlobalPerMinute());
        assertEquals(5000, p.getMaxTextLength());
        assertEquals(400, p.getMaxExpandRatio());
        assertEquals(100, p.getMaxCondenseRatio());
        assertEquals(3000, p.getMaxContinueLength());
        assertEquals(500, p.getCostPerChars());
        assertEquals(20, p.getMaxCostPerRequest());
        assertEquals(120, p.getLightPerMinute());
        assertEquals(10, p.getTaskCost());
        assertEquals(2, p.getSummaryCost());
        assertEquals(200000, p.getMaxContentLength());
    }

    @Test
    void AI限流属性应支持setterGetter往返() {
        AiRateLimitProperties p = new AiRateLimitProperties();
        p.setEnabled(false);
        p.setPerMinute(33);
        p.setPerDay(444);
        p.setGlobalPerMinute(555);
        p.setMaxTextLength(666);
        p.setMaxExpandRatio(777);
        p.setMaxCondenseRatio(888);
        p.setMaxContinueLength(999);
        p.setCostPerChars(11);
        p.setMaxCostPerRequest(22);
        p.setLightPerMinute(7);
        p.setTaskCost(8);
        p.setSummaryCost(9);
        p.setMaxContentLength(12345);

        assertFalse(p.isEnabled());
        assertEquals(33, p.getPerMinute());
        assertEquals(444, p.getPerDay());
        assertEquals(555, p.getGlobalPerMinute());
        assertEquals(666, p.getMaxTextLength());
        assertEquals(777, p.getMaxExpandRatio());
        assertEquals(888, p.getMaxCondenseRatio());
        assertEquals(999, p.getMaxContinueLength());
        assertEquals(11, p.getCostPerChars());
        assertEquals(22, p.getMaxCostPerRequest());
        assertEquals(7, p.getLightPerMinute());
        assertEquals(8, p.getTaskCost());
        assertEquals(9, p.getSummaryCost());
        assertEquals(12345, p.getMaxContentLength());
    }

    @Test
    void 支付宝属性应支持全部字段往返() {
        AlipayProperties p = new AlipayProperties();
        assertNull(p.getAppId());
        assertNull(p.getMerchantPrivateKey());
        assertNull(p.getPublicKey());
        assertNull(p.getNotifyUrl());
        assertNull(p.getReturnUrl());
        assertNull(p.getSignType());
        assertNull(p.getCharset());
        assertNull(p.getGatewayUrl());

        p.setAppId("app-1");
        p.setMerchantPrivateKey("private-key");
        p.setPublicKey("public-key");
        p.setNotifyUrl("https://notify");
        p.setReturnUrl("https://return");
        p.setSignType("RSA2");
        p.setCharset("UTF-8");
        p.setGatewayUrl("https://gateway");

        assertEquals("app-1", p.getAppId());
        assertEquals("private-key", p.getMerchantPrivateKey());
        assertEquals("public-key", p.getPublicKey());
        assertEquals("https://notify", p.getNotifyUrl());
        assertEquals("https://return", p.getReturnUrl());
        assertEquals("RSA2", p.getSignType());
        assertEquals("UTF-8", p.getCharset());
        assertEquals("https://gateway", p.getGatewayUrl());
    }

    @Test
    void 作家收入与章节价格属性应支持BigDecimal往返() {
        AuthorIncomeProperties income = new AuthorIncomeProperties();
        assertNull(income.getTaxRate());
        assertNull(income.getShareProportion());
        assertNull(income.getExchangeProportion());

        BigDecimal tax = new BigDecimal("0.05");
        BigDecimal share = new BigDecimal("0.7");
        BigDecimal exchange = new BigDecimal("100");
        income.setTaxRate(tax);
        income.setShareProportion(share);
        income.setExchangeProportion(exchange);
        assertEquals(tax, income.getTaxRate());
        assertEquals(share, income.getShareProportion());
        assertEquals(exchange, income.getExchangeProportion());

        BookPriceProperties price = new BookPriceProperties();
        assertNull(price.getWordCount());
        assertNull(price.getValue());
        BigDecimal words = new BigDecimal("1000");
        BigDecimal value = new BigDecimal("5");
        price.setWordCount(words);
        price.setValue(value);
        assertEquals(words, price.getWordCount());
        assertEquals(value, price.getValue());
    }

    @Test
    void 文件存储属性应支持全部字段往返() {
        OssProperties p = new OssProperties();
        assertNull(p.getEndpoint());
        assertNull(p.getKeyId());
        assertNull(p.getKeySecret());
        assertNull(p.getFileHost());
        assertNull(p.getBucketName());
        assertNull(p.getWebUrl());

        p.setEndpoint("https://oss");
        p.setKeyId("id");
        p.setKeySecret("secret");
        p.setFileHost("https://file");
        p.setBucketName("bucket");
        p.setWebUrl("https://web");

        assertEquals("https://oss", p.getEndpoint());
        assertEquals("id", p.getKeyId());
        assertEquals("secret", p.getKeySecret());
        assertEquals("https://file", p.getFileHost());
        assertEquals("bucket", p.getBucketName());
        assertEquals("https://web", p.getWebUrl());
    }

    @Test
    void 线程池属性应支持全部字段往返() {
        ThreadPoolProperties p = new ThreadPoolProperties();
        assertNull(p.getCorePoolSize());
        assertNull(p.getMaximumPoolSize());
        assertNull(p.getKeepAliveTime());
        assertNull(p.getQueueSize());

        p.setCorePoolSize(4);
        p.setMaximumPoolSize(16);
        p.setKeepAliveTime(60L);
        p.setQueueSize(100);

        assertEquals(Integer.valueOf(4), p.getCorePoolSize());
        assertEquals(Integer.valueOf(16), p.getMaximumPoolSize());
        assertEquals(Long.valueOf(60L), p.getKeepAliveTime());
        assertEquals(Integer.valueOf(100), p.getQueueSize());
    }

    @Test
    void 网站属性应支持全部字段往返() {
        WebsiteProperties p = new WebsiteProperties();
        assertNull(p.getName());
        assertNull(p.getDomain());
        assertNull(p.getKeyword());
        assertNull(p.getDescription());
        assertNull(p.getQq());

        p.setName("小说站");
        p.setDomain("https://novel.example");
        p.setKeyword("小说");
        p.setDescription("在线阅读");
        p.setQq("123456");

        assertEquals("小说站", p.getName());
        assertEquals("https://novel.example", p.getDomain());
        assertEquals("小说", p.getKeyword());
        assertEquals("在线阅读", p.getDescription());
        assertEquals("123456", p.getQq());
    }
}
