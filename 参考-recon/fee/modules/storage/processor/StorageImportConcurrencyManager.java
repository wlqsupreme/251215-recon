package org.bsq.tms.fee.modules.storage.processor;

import cn.hutool.core.util.StrUtil;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Component;

/**
 * 存储导入并发控制管理器
 * 使用 Redis Sorted Set 实现并发控制，支持自动过期清理
 */
@Slf4j
@Component
public class StorageImportConcurrencyManager {

    private final StringRedisTemplate stringRedisTemplate;
    private final int maxConcurrentProcesses;
    private final long concurrencyTimeoutSeconds;

    public StorageImportConcurrencyManager(
            @Autowired(required = false) StringRedisTemplate stringRedisTemplate,
            @Value("${storage.import.max-concurrent:4}") int maxConcurrentProcesses,
            @Value("${storage.import.concurrency-timeout-seconds:1200}") long concurrencyTimeoutSeconds) {
        this.stringRedisTemplate = stringRedisTemplate;
        this.maxConcurrentProcesses = maxConcurrentProcesses;
        this.concurrencyTimeoutSeconds = concurrencyTimeoutSeconds;
    }

    /**
     * 尝试获取并发配额
     * 简化逻辑：允许并发情况下略微超出限制
     * 
     * @param concurrencySetKey Redis Sorted Set 的 key
     * @param member 并发成员标识（key）
     * @return 如果获取成功返回member，如果获取失败返回null，如果不需要并发控制返回空字符串
     */
    public String tryAcquireConcurrencySlot(String concurrencySetKey, String member) {
        if (maxConcurrentProcesses <= 0) {
            return "";
        }
        if (stringRedisTemplate == null) {
            log.warn("[CONCURRENCY] RedisTemplate未配置，无法限制并发，默认放行 | member={}", member);
            return "";
        }
        if (StrUtil.isBlank(member) || StrUtil.isBlank(concurrencySetKey)) {
            return "";
        }

        long currentTime = System.currentTimeMillis();
        long expireThreshold = currentTime - concurrencyTimeoutSeconds * 1000;

        // 清理过期的成员（使用 Sorted Set，score 为时间戳）
        cleanupExpiredMembers(concurrencySetKey, expireThreshold);

        // 获取当前有效的并发数（排除过期成员）
        Long current = stringRedisTemplate.opsForZSet().count(concurrencySetKey,
                expireThreshold,
                Double.MAX_VALUE);
        if (current != null && current >= maxConcurrentProcesses) {
            log.info("[CONCURRENCY] 当前并发数已达上限({})，跳过本次处理 | member={}",
                    maxConcurrentProcesses, member);
            return null;
        }

        // 添加成员，使用 Sorted Set，score 为当前时间戳，用于过期判断
        stringRedisTemplate.opsForZSet().add(concurrencySetKey, member, currentTime);

        log.debug("[CONCURRENCY] 获取并发配额成功 | member={}, current={}, timeout={}s",
                member, current, concurrencyTimeoutSeconds);
        return member;
    }

    /**
     * 释放并发配额
     * 
     * @param concurrencySetKey Redis Sorted Set 的 key
     * @param member 并发成员标识
     */
    public void releaseConcurrencySlot(String concurrencySetKey, String member) {
        if (stringRedisTemplate == null || StrUtil.isBlank(member) || StrUtil.isBlank(concurrencySetKey)) {
            return;
        }
        stringRedisTemplate.opsForZSet().remove(concurrencySetKey, member);
    }

    /**
     * 清理过期的并发控制成员
     * 使用 Sorted Set，score 为时间戳，删除 score < expireThreshold 的成员
     * 
     * @param concurrencySetKey Redis Sorted Set 的 key
     * @param expireThreshold 过期阈值（时间戳），score < 此值的成员将被删除
     */
    private void cleanupExpiredMembers(String concurrencySetKey, long expireThreshold) {
        if (stringRedisTemplate == null || StrUtil.isBlank(concurrencySetKey)) {
            return;
        }
        try {
            // 删除 score < expireThreshold 的所有成员
            Long removed = stringRedisTemplate.opsForZSet().removeRangeByScore(
                    concurrencySetKey,
                    Double.NEGATIVE_INFINITY,
                    expireThreshold);
            if (removed != null && removed > 0) {
                log.debug("[CONCURRENCY] 清理过期并发控制成员 | removed={}, threshold={}", removed, expireThreshold);
            }
        } catch (Exception e) {
            log.warn("[CONCURRENCY] 清理过期并发控制成员失败 | error={}", e.getMessage());
        }
    }

    /**
     * 获取当前并发数
     * 
     * @param concurrencySetKey Redis Sorted Set 的 key
     * @return 当前有效的并发数
     */
    public long getCurrentConcurrency(String concurrencySetKey) {
        if (stringRedisTemplate == null || StrUtil.isBlank(concurrencySetKey)) {
            return 0;
        }
        long expireThreshold = System.currentTimeMillis() - concurrencyTimeoutSeconds * 1000;
        cleanupExpiredMembers(concurrencySetKey, expireThreshold);
        Long count = stringRedisTemplate.opsForZSet().count(concurrencySetKey,
                expireThreshold,
                Double.MAX_VALUE);
        return count != null ? count : 0;
    }
}

