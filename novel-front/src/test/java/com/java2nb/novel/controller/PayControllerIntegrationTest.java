package com.java2nb.novel.controller;

import com.java2nb.novel.core.config.AlipayProperties;
import com.java2nb.novel.service.OrderService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.converter.json.MappingJackson2HttpMessageConverter;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.security.KeyPair;
import java.security.KeyPairGenerator;
import java.util.Base64;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/**
 * PayController 集成测试：未登录支付跳转与回调签名失败分支。
 * 支付下单+Alipay SDK 表单生成分支依赖真实密钥与外网网关，standalone 下不可测，见报告说明。
 */
class PayControllerIntegrationTest {

    private AlipayProperties properties;
    private OrderService orderService;
    private PayController controller;
    private MockMvc mockMvc;
    private String privateKey;

    @BeforeEach
    void setUp() throws Exception {
        // 用真实 RSA 密钥对，使验签逻辑可被真实执行（失败分支不再依赖 SDK 抛异常）
        KeyPairGenerator generator = KeyPairGenerator.getInstance("RSA");
        generator.initialize(2048);
        KeyPair keyPair = generator.generateKeyPair();
        String publicKey = Base64.getEncoder().encodeToString(keyPair.getPublic().getEncoded());
        privateKey = Base64.getEncoder().encodeToString(keyPair.getPrivate().getEncoded());

        properties = mock(AlipayProperties.class);
        when(properties.getGatewayUrl()).thenReturn("https://openapi.alipay.com/gateway.do");
        when(properties.getAppId()).thenReturn("test-app-id");
        when(properties.getMerchantPrivateKey()).thenReturn(privateKey);
        when(properties.getPublicKey()).thenReturn(publicKey);
        when(properties.getCharset()).thenReturn("UTF-8");
        when(properties.getSignType()).thenReturn("RSA2");
        when(properties.getReturnUrl()).thenReturn("http://localhost/return");
        when(properties.getNotifyUrl()).thenReturn("http://localhost/notify");

        orderService = mock(OrderService.class);
        controller = new PayController(properties, orderService);
        mockMvc = MockMvcBuilders.standaloneSetup(controller)
            .setMessageConverters(new MappingJackson2HttpMessageConverter())
            .build();
    }

    @Test
    void 未登录支付_跳转到登录页且不创建订单() throws Exception {
        mockMvc.perform(post("/pay/aliPay").param("payAmount", "100"))
            .andExpect(status().is3xxRedirection())
            .andExpect(redirectedUrl("/user/login.html?originUrl=/pay/index.html"));
        verifyNoInteractions(orderService);
    }

    /**
     * 按支付宝规则拼接待签串（去掉 sign/sign_type，按键名排序，k=v 以 & 连接）后做 RSA2 签名
     */
    private String sign(Map<String, String> params) throws Exception {
        List<String> keys = new ArrayList<>(params.keySet());
        Collections.sort(keys);
        StringBuilder content = new StringBuilder();
        for (String key : keys) {
            if ("sign".equals(key) || "sign_type".equals(key)) {
                continue;
            }
            String value = params.get(key);
            if (value == null || value.isEmpty()) {
                continue;
            }
            if (content.length() > 0) {
                content.append('&');
            }
            content.append(key).append('=').append(value);
        }
        return com.alipay.api.internal.util.AlipaySignature.rsaSign(content.toString(), privateKey, "UTF-8",
            "RSA2");
    }

    @Test
    void 回调_签名校验失败时返回fail且不更新订单() throws Exception {
        MockHttpServletRequest request = new MockHttpServletRequest("POST", "/pay/aliPay/notify");
        request.addParameter("out_trade_no", "123");
        request.addParameter("trade_no", "T1");
        request.addParameter("trade_status", "TRADE_SUCCESS");
        // 合法 Base64 但与原报文不匹配的签名
        request.addParameter("sign", Base64.getEncoder().encodeToString(new byte[256]));
        request.addParameter("sign_type", "RSA2");
        MockHttpServletResponse response = new MockHttpServletResponse();

        assertDoesNotThrow(() -> controller.aliPayNotify(request, response));
        assertEquals("fail", response.getContentAsString().trim());
        verifyNoInteractions(orderService);
    }

    @Test
    void 回调_签名校验通过时更新订单并返回success() throws Exception {
        Map<String, String> params = new HashMap<>();
        params.put("out_trade_no", "123");
        params.put("trade_no", "T1");
        params.put("trade_status", "TRADE_SUCCESS");
        String sign = sign(params);

        MockHttpServletRequest request = new MockHttpServletRequest("POST", "/pay/aliPay/notify");
        params.forEach(request::addParameter);
        request.addParameter("sign", sign);
        request.addParameter("sign_type", "RSA2");
        MockHttpServletResponse response = new MockHttpServletResponse();

        controller.aliPayNotify(request, response);

        assertEquals("success", response.getContentAsString().trim());
        verify(orderService).updatePayOrder(123L, "T1", 1);
    }

    @Test
    void 回调_交易未成功时不更新订单() throws Exception {
        Map<String, String> params = new HashMap<>();
        params.put("out_trade_no", "123");
        params.put("trade_no", "T1");
        params.put("trade_status", "WAIT_BUYER_PAY");
        String sign = sign(params);

        MockHttpServletRequest request = new MockHttpServletRequest("POST", "/pay/aliPay/notify");
        params.forEach(request::addParameter);
        request.addParameter("sign", sign);
        request.addParameter("sign_type", "RSA2");
        MockHttpServletResponse response = new MockHttpServletResponse();

        controller.aliPayNotify(request, response);

        assertEquals("success", response.getContentAsString().trim());
        verifyNoInteractions(orderService);
    }
}
