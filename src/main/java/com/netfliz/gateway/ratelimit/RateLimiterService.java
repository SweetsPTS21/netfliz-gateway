package com.netfliz.gateway.ratelimit;

import io.github.bucket4j.Bandwidth;
import io.github.bucket4j.Bucket;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Rate limiter service using in-memory buckets with Redis for distributed
 * counting
 * Falls back to pure in-memory when Redis is unavailable
 */
@Slf4j
@Service
public class RateLimiterService {

    private final StringRedisTemplate redisTemplate;
    private final int requestsPerMinute;
    private final boolean enabled;

    // In-memory rate limiting using Bucket4j
    private final Map<String, Bucket> buckets = new ConcurrentHashMap<>();

    public RateLimiterService(
            StringRedisTemplate redisTemplate,
            @Value("${gateway.rate-limit.requests-per-minute:100}") int requestsPerMinute,
            @Value("${gateway.rate-limit.enabled:true}") boolean enabled) {
        this.redisTemplate = redisTemplate;
        this.requestsPerMinute = requestsPerMinute;
        this.enabled = enabled;

        log.info("Rate limiter initialized: enabled={}, requestsPerMinute={}", enabled, requestsPerMinute);
    }

    public boolean tryAcquire(String key) {
        if (!enabled) {
            return true;
        }

        // Try Redis-based rate limiting first
        try {
            return tryAcquireRedis(key);
        } catch (Exception e) {
            log.debug("Redis rate limiting failed, falling back to in-memory: {}", e.getMessage());
            return tryAcquireInMemory(key);
        }
    }

    private boolean tryAcquireRedis(String key) {
        String redisKey = "ratelimit:" + key;
        Long currentCount = redisTemplate.opsForValue().increment(redisKey);

        if (currentCount == null) {
            return true;
        }

        // Set expiry on first request
        if (currentCount == 1) {
            redisTemplate.expire(redisKey, Duration.ofMinutes(1));
        }

        boolean allowed = currentCount <= requestsPerMinute;
        if (!allowed) {
            log.debug("Rate limit exceeded for key: {} (count: {})", key, currentCount);
        }

        return allowed;
    }

    private boolean tryAcquireInMemory(String key) {
        Bucket bucket = buckets.computeIfAbsent(key, this::createBucket);
        boolean acquired = bucket.tryConsume(1);

        if (!acquired) {
            log.debug("Rate limit exceeded for key: {}", key);
        }

        return acquired;
    }

    private Bucket createBucket(String key) {
        Bandwidth bandwidth = Bandwidth.builder()
                .capacity(requestsPerMinute)
                .refillGreedy(requestsPerMinute, Duration.ofMinutes(1))
                .build();

        return Bucket.builder()
                .addLimit(bandwidth)
                .build();
    }

    public long getAvailableTokens(String key) {
        if (!enabled) {
            return Long.MAX_VALUE;
        }

        try {
            String redisKey = "ratelimit:" + key;
            String countStr = redisTemplate.opsForValue().get(redisKey);
            if (countStr == null) {
                return requestsPerMinute;
            }
            long used = Long.parseLong(countStr);
            return Math.max(0, requestsPerMinute - used);
        } catch (Exception e) {
            Bucket bucket = buckets.get(key);
            return bucket != null ? bucket.getAvailableTokens() : requestsPerMinute;
        }
    }
}
