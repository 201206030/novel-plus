package com.java2nb.novel.core.config;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.concurrent.CountDownLatch;
import java.util.concurrent.LinkedBlockingDeque;
import java.util.concurrent.RejectedExecutionException;
import java.util.concurrent.ThreadPoolExecutor;
import java.util.concurrent.TimeUnit;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * 线程池配置单元测试。
 *
 * <p>覆盖：按配置属性构造线程池、AI 专用线程池固定参数、队列满时采用 AbortPolicy 拒绝。</p>
 */
class ThreadPoolConfigTest {

    private final ThreadPoolConfig config = new ThreadPoolConfig();

    private ThreadPoolProperties properties(int core, int max, long keepAlive, int queue) {
        ThreadPoolProperties properties = new ThreadPoolProperties();
        properties.setCorePoolSize(core);
        properties.setMaximumPoolSize(max);
        properties.setKeepAliveTime(keepAlive);
        properties.setQueueSize(queue);
        return properties;
    }

    @Test
    @DisplayName("按配置属性构造通用线程池")
    void threadPoolExecutorFromProperties() {
        ThreadPoolExecutor executor = config.threadPoolExecutor(properties(2, 8, 30L, 64));
        try {
            assertThat(executor.getCorePoolSize()).isEqualTo(2);
            assertThat(executor.getMaximumPoolSize()).isEqualTo(8);
            assertThat(executor.getKeepAliveTime(TimeUnit.SECONDS)).isEqualTo(30L);
            assertThat(executor.getQueue()).isInstanceOf(LinkedBlockingDeque.class);
            assertThat(((LinkedBlockingDeque<?>) executor.getQueue()).remainingCapacity()).isEqualTo(64);
            assertThat(executor.getRejectedExecutionHandler())
                .isInstanceOf(ThreadPoolExecutor.AbortPolicy.class);
        } finally {
            executor.shutdownNow();
        }
    }

    @Test
    @DisplayName("AI 创作线程池固定为 1/2/60s/队列 30，与页面线程隔离")
    void aiTaskExecutorFixedParameters() {
        ThreadPoolExecutor executor = config.aiTaskExecutor();
        try {
            assertThat(executor.getCorePoolSize()).isEqualTo(1);
            assertThat(executor.getMaximumPoolSize()).isEqualTo(2);
            assertThat(executor.getKeepAliveTime(TimeUnit.SECONDS)).isEqualTo(60L);
            assertThat(((LinkedBlockingDeque<?>) executor.getQueue()).remainingCapacity()).isEqualTo(30);
            assertThat(executor.getRejectedExecutionHandler())
                .isInstanceOf(ThreadPoolExecutor.AbortPolicy.class);
        } finally {
            executor.shutdownNow();
        }
    }

    @Test
    @DisplayName("队列与最大线程都占满后，新任务被 AbortPolicy 直接拒绝")
    void rejectWhenSaturated() throws InterruptedException {
        ThreadPoolExecutor executor = config.threadPoolExecutor(properties(1, 1, 30L, 1));
        CountDownLatch running = new CountDownLatch(1);
        CountDownLatch release = new CountDownLatch(1);
        try {
            executor.execute(() -> {
                running.countDown();
                try {
                    release.await(5, TimeUnit.SECONDS);
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                }
            });
            assertThat(running.await(5, TimeUnit.SECONDS)).isTrue();
            // 第二个任务进队列
            executor.execute(() -> {
            });
            assertThat(executor.getQueue()).hasSize(1);

            assertThatThrownBy(() -> executor.execute(() -> {
            })).isInstanceOf(RejectedExecutionException.class);
        } finally {
            release.countDown();
            executor.shutdownNow();
        }
    }
}
