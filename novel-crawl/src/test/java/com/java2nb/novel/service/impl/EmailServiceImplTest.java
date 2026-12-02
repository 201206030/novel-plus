package com.java2nb.novel.service.impl;

import jakarta.mail.Session;
import jakarta.mail.internet.MimeMessage;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.test.util.ReflectionTestUtils;
import org.thymeleaf.TemplateEngine;
import org.thymeleaf.context.Context;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * EmailServiceImpl 邮件发送与模板渲染测试
 */
class EmailServiceImplTest {

    private JavaMailSender mailSender;
    private TemplateEngine templateEngine;
    private EmailServiceImpl service;

    @BeforeEach
    void setUp() {
        mailSender = mock(JavaMailSender.class);
        templateEngine = mock(TemplateEngine.class);
        service = new EmailServiceImpl(mailSender, templateEngine);
        ReflectionTestUtils.setField(service, "fromEmail", "from@example.com");
        ReflectionTestUtils.setField(service, "nickName", "系统");
        when(mailSender.createMimeMessage()).thenReturn(new MimeMessage((Session) null));
    }

    @Test
    void 应渲染模板并发送HTML邮件() throws Exception {
        when(templateEngine.process(anyString(), any(Context.class))).thenReturn("<html>正文</html>");

        service.sendHtmlEmail("告警", "disk_alert", Map.of("level", "WARNING"), List.of("to@example.com"));

        ArgumentCaptor<Context> context = ArgumentCaptor.forClass(Context.class);
        verify(templateEngine).process(org.mockito.ArgumentMatchers.eq("disk_alert"), context.capture());
        assertEquals("WARNING", context.getValue().getVariable("level"));
        verify(mailSender).send(any(MimeMessage.class));
    }

    @Test
    void 模板渲染失败应被吞掉且不发送邮件() {
        when(templateEngine.process(anyString(), any(Context.class))).thenThrow(new RuntimeException("boom"));

        service.sendHtmlEmail("告警", "disk_alert", Map.of(), List.of("to@example.com"));

        verify(mailSender, never()).send(any(MimeMessage.class));
    }
}
