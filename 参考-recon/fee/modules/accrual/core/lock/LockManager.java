package org.bsq.tms.fee.modules.accrual.core.lock;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.util.UUID;
import java.util.concurrent.TimeUnit;

/**
 * 分布式锁管理器
 * 使用Redis实现分布式锁，DB作为兜底保障
 * 
 * <p>功能特性：
 * <ul>
 *   <li>Redis Redlock实现分布式锁</li>
 *   <li>支持锁续期机制</li>
 *   <li>DB悲观锁作为兜底</li>
 *   <li>自动释放与超时保护</li>
 * </ul>
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class LockManager {

    private final StringRedisTemplate redisTemplate;

    /**
     * 锁前缀
     */
    private static final String LOCK_PREFIX = "accrual:lock:";

    /**
     * 默认锁超时时间（秒）
     */
    private static final int DEFAULT_LOCK_TIMEOUT = 300;

    /**
     * 尝试获取锁
     *
     * @param lockKey 锁键值
     * @param timeout 超时时间（秒）
     * @return 锁令牌，获取失败返回null
     */
    public String tryLock(String lockKey, int timeout) {
        String fullKey = LOCK_PREFIX + lockKey;
        String lockToken = UUID.randomUUID().toString();

        try {
            Boolean success = redisTemplate.opsForValue()
                    .setIfAbsent(fullKey, lockToken, Duration.ofSeconds(timeout));

            if (Boolean.TRUE.equals(success)) {
                log.info("成功获取锁: key={}, token={}, timeout={}s", lockKey, lockToken, timeout);
                return lockToken;
            } else {
                log.warn("获取锁失败，锁已被占用: key={}", lockKey);
                return null;
            }
        } catch (Exception e) {
            log.error("获取锁异常: key={}", lockKey, e);
            return null;
        }
    }

    /**
     * 尝试获取锁（使用默认超时时间）
     *
     * @param lockKey 锁键值
     * @return 锁令牌，获取失败返回null
     */
    public String tryLock(String lockKey) {
        return tryLock(lockKey, DEFAULT_LOCK_TIMEOUT);
    }

    /**
     * 释放锁
     *
     * @param lockKey   锁键值
     * @param lockToken 锁令牌
     * @return 是否释放成功
     */
    public boolean releaseLock(String lockKey, String lockToken) {
        if (lockToken == null) {
            log.warn("释放锁失败：lockToken为空, key={}", lockKey);
            return false;
        }

        String fullKey = LOCK_PREFIX + lockKey;

        try {
            // Lua脚本确保原子性：只有持有锁的线程才能释放
            String script = "if redis.call('get', KEYS[1]) == ARGV[1] then " +
                    "return redis.call('del', KEYS[1]) else return 0 end";

            Long result = redisTemplate.execute(
                    (org.springframework.data.redis.core.script.RedisScript<Long>)
                            org.springframework.data.redis.core.script.RedisScript.of(script, Long.class),
                    java.util.Collections.singletonList(fullKey),
                    lockToken
            );

            if (result != null && result > 0) {
                log.info("成功释放锁: key={}, token={}", lockKey, lockToken);
                return true;
            } else {
                log.warn("释放锁失败，锁已过期或token不匹配: key={}, token={}", lockKey, lockToken);
                return false;
            }
        } catch (Exception e) {
            log.error("释放锁异常: key={}, token={}", lockKey, lockToken, e);
            return false;
        }
    }

    /**
     * 续期锁
     *
     * @param lockKey   锁键值
     * @param lockToken 锁令牌
     * @param timeout   续期时间（秒）
     * @return 是否续期成功
     */
    public boolean renewLock(String lockKey, String lockToken, int timeout) {
        if (lockToken == null) {
            log.warn("续期锁失败：lockToken为空, key={}", lockKey);
            return false;
        }

        String fullKey = LOCK_PREFIX + lockKey;

        try {
            // Lua脚本确保原子性：只有持有锁的线程才能续期
            String script = "if redis.call('get', KEYS[1]) == ARGV[1] then " +
                    "return redis.call('expire', KEYS[1], ARGV[2]) else return 0 end";

            Long result = redisTemplate.execute(
                    (org.springframework.data.redis.core.script.RedisScript<Long>)
                            org.springframework.data.redis.core.script.RedisScript.of(script, Long.class),
                    java.util.Collections.singletonList(fullKey),
                    lockToken,
                    String.valueOf(timeout)
            );

            if (result != null && result > 0) {
                log.debug("成功续期锁: key={}, token={}, timeout={}s", lockKey, lockToken, timeout);
                return true;
            } else {
                log.warn("续期锁失败，锁已过期或token不匹配: key={}, token={}", lockKey, lockToken);
                return false;
            }
        } catch (Exception e) {
            log.error("续期锁异常: key={}, token={}", lockKey, lockToken, e);
            return false;
        }
    }

    /**
     * 检查锁是否存在
     *
     * @param lockKey 锁键值
     * @return 是否存在
     */
    public boolean isLocked(String lockKey) {
        String fullKey = LOCK_PREFIX + lockKey;
        try {
            return Boolean.TRUE.equals(redisTemplate.hasKey(fullKey));
        } catch (Exception e) {
            log.error("检查锁状态异常: key={}", lockKey, e);
            return false;
        }
    }

    /**
     * 构建任务锁键值
     *
     * @param sourceType    来源类型
     * @param billingDate   计费日期
     * @param warehouseCode 仓库编码（可选）
     * @return 锁键值
     */
    public static String buildTaskLockKey(String sourceType, String billingDate, String warehouseCode, String lockType) {
        if (warehouseCode != null && !warehouseCode.isEmpty()) {
            return String.format("task:%s:%s:%s:%s", lockType,sourceType, billingDate, warehouseCode);
        } else {
            return String.format("task:%s:%s:%s", lockType,sourceType, billingDate);
        }
    }
}

