package org.bsq.tms.fee.common.config;

import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.concurrent.*;

/**
 * 通用线程池配置
 * 用于异步处理耗时操作，避免阻塞主线程
 * 
 * <p>配置项（可在application.yml中配置）：
 * <ul>
 *   <li>common.thread-pool.core-pool-size: 核心线程数，默认根据CPU核心数动态计算（最小2，最大8）</li>
 *   <li>common.thread-pool.maximum-pool-size: 最大线程数，默认核心线程数+4</li>
 *   <li>common.thread-pool.queue-capacity: 队列大小，默认1000</li>
 *   <li>common.thread-pool.keep-alive-time: 空闲线程存活时间（秒），默认60</li>
 * </ul>
 */
@Slf4j
@Configuration
public class CommonThreadPoolConfig {

    /**
     * 核心线程数
     * 如果未配置，则根据CPU核心数动态计算：max(2, min(8, cpuCores / 2))
     */
    @Value("${common.thread-pool.core-pool-size:0}")
    private Integer corePoolSizeConfig;

    /**
     * 最大线程数
     * 如果未配置，则使用核心线程数 + 4
     */
    @Value("${common.thread-pool.maximum-pool-size:0}")
    private Integer maximumPoolSizeConfig;

    /**
     * 队列大小
     * 默认1000
     */
    @Value("${common.thread-pool.queue-capacity:1000}")
    private Integer queueCapacity;

    /**
     * 空闲线程存活时间（秒）
     * 默认60秒
     */
    @Value("${common.thread-pool.keep-alive-time:60}")
    private Long keepAliveTime;

    /**
     * 通用线程池
     * 用于异步处理耗时操作，如批量更新、数据导入等
     */
    @Bean(name = "commonThreadPoolExecutor")
    public ThreadPoolExecutor commonThreadPoolExecutor() {
        int cpuCores = Runtime.getRuntime().availableProcessors();
        
        // 核心线程数：如果配置了则使用配置值，否则根据CPU核心数动态计算
        int corePoolSize;
        if (corePoolSizeConfig != null && corePoolSizeConfig > 0) {
            corePoolSize = corePoolSizeConfig;
        } else {
            // 默认：CPU核心数的一半，但最小2，最大8
            corePoolSize = Math.max(2, Math.min(8, cpuCores / 2));
        }
        
        // 最大线程数：如果配置了则使用配置值，否则使用核心线程数 + 4
        int maximumPoolSize;
        if (maximumPoolSizeConfig != null && maximumPoolSizeConfig > 0) {
            maximumPoolSize = maximumPoolSizeConfig;
        } else {
            maximumPoolSize = corePoolSize + 4;
        }
        
        // 确保最大线程数 >= 核心线程数
        if (maximumPoolSize < corePoolSize) {
            log.warn("最大线程数({})小于核心线程数({})，自动调整为{}", maximumPoolSize, corePoolSize, corePoolSize);
            maximumPoolSize = corePoolSize;
        }
        
        TimeUnit unit = TimeUnit.SECONDS;
        BlockingQueue<Runnable> workQueue = new LinkedBlockingQueue<>(queueCapacity);
        
        // 线程工厂：自定义线程命名，便于监控和调试
        ThreadFactory threadFactory = new ThreadFactory() {
            private int threadNumber = 1;
            @Override
            public Thread newThread(Runnable r) {
                Thread thread = new Thread(r, "common-pool-" + threadNumber++);
                thread.setDaemon(false);
                return thread;
            }
        };
        
        // 拒绝策略：直接丢弃任务并打印日志
        // 当线程池和队列都满时，丢弃任务并记录日志，避免阻塞调用线程
        RejectedExecutionHandler handler = new RejectedExecutionHandler() {
            @Override
            public void rejectedExecution(Runnable r, ThreadPoolExecutor executor) {
                log.error("线程池任务被拒绝: poolSize={}, activeCount={}, queueSize={}, completedTaskCount={}, task={}",
                        executor.getPoolSize(),
                        executor.getActiveCount(),
                        executor.getQueue().size(),
                        executor.getCompletedTaskCount(),
                        r.getClass().getSimpleName());
            }
        };

        ThreadPoolExecutor executor = new ThreadPoolExecutor(
                corePoolSize,
                maximumPoolSize,
                keepAliveTime,
                unit,
                workQueue,
                threadFactory,
                handler
        );

        log.info("通用线程池初始化完成: cpuCores={}, corePoolSize={}, maximumPoolSize={}, queueCapacity={}, keepAliveTime={}s",
                cpuCores, corePoolSize, maximumPoolSize, queueCapacity, keepAliveTime);

        return executor;
    }
}
