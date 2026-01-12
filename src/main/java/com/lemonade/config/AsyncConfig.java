package com.lemonade.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableAsync;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;

import java.util.concurrent.Executor;

/**
 * Configuration for asynchronous task execution.
 * 
 * <p>Configures a dedicated thread pool for file processing operations.
 * Using a separate executor allows fine-tuned control over concurrent
 * file processing jobs without affecting other async operations.
 * 
 * <p>Thread pool sizing rationale:
 * <ul>
 *   <li>Core pool (5 threads): Handles typical concurrent load</li>
 *   <li>Max pool (10 threads): Scales up during peak load</li>
 *   <li>Queue capacity (100): Buffers burst requests before rejecting</li>
 * </ul>
 * 
 * <p>This configuration supports:
 * <ul>
 *   <li>5-10 simultaneous file processing jobs</li>
 *   <li>Up to 100 jobs queued waiting for execution</li>
 *   <li>Graceful shutdown (waits up to 60s for tasks to complete)</li>
 * </ul>
 */
@Configuration
@EnableAsync
public class AsyncConfig {

    /**
     * Creates an executor for async file processing operations.
     * 
     * <p>Thread pool configuration:
     * <ul>
     *   <li><b>Core pool size: 5</b> - Minimum threads kept alive, suitable for normal load</li>
     *   <li><b>Max pool size: 10</b> - Maximum threads during peak load</li>
     *   <li><b>Queue capacity: 100</b> - Number of tasks to queue before rejecting</li>
     *   <li><b>Thread name prefix: "file-processor-"</b> - Easy identification in logs and thread dumps</li>
     *   <li><b>Wait for tasks on shutdown: true</b> - Completes running tasks before shutting down</li>
     *   <li><b>Await termination: 60s</b> - Maximum time to wait for task completion on shutdown</li>
     * </ul>
     * 
     * <p>Usage:
     * Methods annotated with {@code @Async("fileProcessingExecutor")} will execute
     * on threads from this pool.
     * 
     * @return configured executor for file processing tasks
     */
    @Bean(name = "fileProcessingExecutor")
    public Executor fileProcessingExecutor() {
        ThreadPoolTaskExecutor executor = new ThreadPoolTaskExecutor();
        
        executor.setCorePoolSize(5);
        executor.setMaxPoolSize(10);
        executor.setQueueCapacity(100);
        executor.setThreadNamePrefix("file-processor-");
        executor.setWaitForTasksToCompleteOnShutdown(true);
        executor.setAwaitTerminationSeconds(60);
        executor.initialize();
        
        return executor;
    }
}
