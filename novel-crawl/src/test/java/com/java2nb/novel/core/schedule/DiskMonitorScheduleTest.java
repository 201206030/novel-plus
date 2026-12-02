package com.java2nb.novel.core.schedule;

import com.java2nb.novel.core.bean.DiskInfo;
import com.java2nb.novel.core.config.DiskMonitorProperties;
import com.java2nb.novel.service.EmailService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.test.util.ReflectionTestUtils;

import java.io.File;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicBoolean;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.atLeastOnce;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

/**
 * DiskMonitorSchedule 磁盘监控逻辑测试（critical 阈值设为101，避免触发 System.exit）
 */
class DiskMonitorScheduleTest {

    private EmailService emailService;
    private DiskMonitorProperties properties;
    private DiskMonitorSchedule schedule;

    @BeforeEach
    void setUp() {
        emailService = mock(EmailService.class);
        properties = new DiskMonitorProperties();
        properties.setRecipients(List.of("admin@example.com"));
        // 真实磁盘使用率不可能超过100，因此不会进入 CRITICAL 分支
        properties.setCriticalThreshold(101.0);
        schedule = new DiskMonitorSchedule(properties, emailService);
    }

    private static double maxUsage() {
        double max = 0;
        for (File root : File.listRoots()) {
            long total = root.getTotalSpace();
            if (total > 0) {
                max = Math.max(max, (double) (total - root.getFreeSpace()) / total * 100);
            }
        }
        return max;
    }

    private AtomicBoolean criticalFlag() {
        return (AtomicBoolean) ReflectionTestUtils.getField(schedule, "criticalAlertSent");
    }

    @Test
    void 所有阈值未达到时不应发送邮件() {
        properties.setWarningThreshold(101);
        properties.setSevereThreshold(101);

        schedule.checkDiskUsage();

        verify(emailService, never()).sendHtmlEmail(anyString(), anyString(), any(), any());
        assertFalse(criticalFlag().get());
    }

    @Test
    void 严重告警标志在无严重告警时应被重置() {
        criticalFlag().set(true);
        properties.setWarningThreshold(101);
        properties.setSevereThreshold(101);

        schedule.checkDiskUsage();

        assertFalse(criticalFlag().get());
    }

    @Test
    void 达到提示阈值应发送INFO邮件() {
        double max = maxUsage();
        properties.setWarningThreshold(Math.max(0, max - 0.5));
        properties.setSevereThreshold(max + 1);

        schedule.checkDiskUsage();

        ArgumentCaptor<String> subject = ArgumentCaptor.forClass(String.class);
        verify(emailService, atLeastOnce()).sendHtmlEmail(subject.capture(), eq("disk_alert"), any(),
            eq(properties.getRecipients()));
        assertTrue(subject.getValue().contains("提示"));
    }

    @Test
    void 达到警告阈值应发送WARNING邮件() {
        double max = maxUsage();
        properties.setWarningThreshold(Math.max(0, max - 2));
        properties.setSevereThreshold(Math.max(0, max - 1));

        schedule.checkDiskUsage();

        ArgumentCaptor<String> subject = ArgumentCaptor.forClass(String.class);
        verify(emailService, atLeastOnce()).sendHtmlEmail(subject.capture(), eq("disk_alert"), any(),
            eq(properties.getRecipients()));
        assertTrue(subject.getValue().contains("警告"));
    }

    @Test
    void 告警邮件应携带完整的模板模型() {
        DiskInfo disk = new DiskInfo("/data", 1024L * 1024 * 1024, 512L * 1024 * 1024, 50.0);

        ReflectionTestUtils.invokeMethod(schedule, "sendAlertEmail", "INFO", List.of(disk));

        ArgumentCaptor<Map> model = ArgumentCaptor.forClass(Map.class);
        verify(emailService).sendHtmlEmail(eq("💡 提示：磁盘使用率超 85%"), eq("disk_alert"), model.capture(),
            eq(properties.getRecipients()));
        assertEquals("提示", model.getValue().get("alertLevel"));
        assertEquals("💡", model.getValue().get("icon"));
        assertEquals("#388e3c", model.getValue().get("levelColor"));
        assertTrue(model.getValue().get("actionText").toString().contains("关注"));
        assertSame(disk, ((List<?>) model.getValue().get("diskInfos")).get(0));
    }

    @Test
    void 各级别的文案与颜色应正确() {
        assertEquals("严重", ReflectionTestUtils.invokeMethod(schedule, "getAlertLevelText", "CRITICAL"));
        assertEquals("警告", ReflectionTestUtils.invokeMethod(schedule, "getAlertLevelText", "WARNING"));
        assertEquals("提示", ReflectionTestUtils.invokeMethod(schedule, "getAlertLevelText", "INFO"));
        assertEquals("通知", ReflectionTestUtils.invokeMethod(schedule, "getAlertLevelText", "OTHER"));

        assertEquals("🚨", ReflectionTestUtils.invokeMethod(schedule, "getIcon", "CRITICAL"));
        assertEquals("⚠️", ReflectionTestUtils.invokeMethod(schedule, "getIcon", "WARNING"));
        assertEquals("💡", ReflectionTestUtils.invokeMethod(schedule, "getIcon", "INFO"));
        assertEquals("📢", ReflectionTestUtils.invokeMethod(schedule, "getIcon", "OTHER"));

        assertEquals("#d32f2f", ReflectionTestUtils.invokeMethod(schedule, "getLevelColor", "CRITICAL"));
        assertEquals("#f57c00", ReflectionTestUtils.invokeMethod(schedule, "getLevelColor", "WARNING"));
        assertEquals("#388e3c", ReflectionTestUtils.invokeMethod(schedule, "getLevelColor", "INFO"));
        assertEquals("#1976d2", ReflectionTestUtils.invokeMethod(schedule, "getLevelColor", "OTHER"));

        assertTrue(((String) ReflectionTestUtils.invokeMethod(schedule, "getSubject", "CRITICAL")).contains("严重"));
        assertTrue(((String) ReflectionTestUtils.invokeMethod(schedule, "getSubject", "WARNING")).contains("警告"));
        assertTrue(((String) ReflectionTestUtils.invokeMethod(schedule, "getSubject", "INFO")).contains("提示"));
        assertEquals("磁盘使用率告警", ReflectionTestUtils.invokeMethod(schedule, "getSubject", "OTHER"));

        assertTrue(((String) ReflectionTestUtils.invokeMethod(schedule, "getActionText", "CRITICAL")).contains("关闭"));
        assertTrue(((String) ReflectionTestUtils.invokeMethod(schedule, "getActionText", "WARNING")).contains("暂停"));
        assertTrue(((String) ReflectionTestUtils.invokeMethod(schedule, "getActionText", "INFO")).contains("关注"));
        assertEquals("", ReflectionTestUtils.invokeMethod(schedule, "getActionText", "OTHER"));
    }
}
