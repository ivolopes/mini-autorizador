package com.vrbenefits.authorizer.infrastructure.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.TaskScheduler;
import org.springframework.scheduling.concurrent.SimpleAsyncTaskScheduler;

import java.util.concurrent.Executor;
import java.util.concurrent.Executors;

@Configuration
public class VirtualThreadConfig {

    /**
     * Overrides the default scheduler so @Scheduled tasks run on virtual threads.
     * spring.threads.virtual.enabled covers Tomcat and @Async, but not @Scheduled.
     */
    @Bean
    public TaskScheduler taskScheduler() {
        var scheduler = new SimpleAsyncTaskScheduler();
        scheduler.setVirtualThreads(true);
        scheduler.setThreadNamePrefix("scheduler-vt-");
        return scheduler;
    }

    /**
     * Named executor for explicit use in components that spawn their own threads
     * (e.g. background fanout, parallel lookups within a single request).
     * Prefer this over Platform threads when work is I/O-bound.
     */
    @Bean("virtualThreadExecutor")
    public Executor virtualThreadExecutor() {
        return Executors.newVirtualThreadPerTaskExecutor();
    }
}
