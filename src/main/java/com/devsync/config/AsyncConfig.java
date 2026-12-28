package com.devsync.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableAsync;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;

import java.util.concurrent.Executor;
import java.util.concurrent.ThreadPoolExecutor;

/**
 * Async thread pool configuration.
 *
 * Two separate pools:
 * 1. gitTaskExecutor — for JGit clone/fetch/diff operations (slow, I/O bound)
 * 2. appTaskExecutor — for WebSocket broadcasting, notifications (fast)
 *
 * Isolation rationale: slow Git operations must not starve fast notification
 * threads.
 */
@Configuration
@EnableAsync
public class AsyncConfig {

    /**
     * Dedicated pool for Git I/O operations.
     * Bounded queue prevents unbounded memory growth if Git ops pile up.
     */
    @Bean(name = "gitTaskExecutor")
    public Executor gitTaskExecutor() {
        ThreadPoolTaskExecutor executor = new ThreadPoolTaskExecutor();
        executor.setCorePoolSize(4);
        executor.setMaxPoolSize(8);
        executor.setQueueCapacity(50);
        executor.setThreadNamePrefix("git-io-");
        // CallerRunsPolicy: if queue full, calling thread runs the task (back-pressure)
        executor.setRejectedExecutionHandler(new ThreadPoolExecutor.CallerRunsPolicy());
        executor.initialize();
        return executor;
    }

    /**
     * General async pool for notifications and WebSocket pushes.
     */
    @Bean(name = "appTaskExecutor")
    public Executor appTaskExecutor() {
        ThreadPoolTaskExecutor executor = new ThreadPoolTaskExecutor();
        executor.setCorePoolSize(8);
        executor.setMaxPoolSize(20);
        executor.setQueueCapacity(200);
        executor.setThreadNamePrefix("app-async-");
        executor.setRejectedExecutionHandler(new ThreadPoolExecutor.CallerRunsPolicy());
        executor.initialize();
        return executor;
    }
}
