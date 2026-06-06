package com.imart.deliveryservice.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Service;
import java.time.Duration;
import java.util.Set;
import java.util.UUID;

/**
 * Manages the FIFO rider pool per dark store using Redis Sorted Set.
 * Score = System.currentTimeMillis() when rider came online.
 * Lowest score = earliest online = first in FIFO queue.
 *
 * Also manages delivery:tried:{orderId} set to track
 * which riders have already been tried for a specific order.
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class RiderPoolService {

    private final RedisTemplate<String, String> redisTemplate;

    private static final String POOL_KEY_PREFIX  = "riders:available:";
    private static final String TRIED_KEY_PREFIX = "delivery:tried:";

    // Rider Pool

    /**
     * Add rider to FIFO pool when they come online.
     * Score = current timestamp → FIFO ordering guaranteed.
     */
    public void addRiderToPool(String darkStoreId, String riderId) {
        String key = POOL_KEY_PREFIX + darkStoreId;
        double score = System.currentTimeMillis();
        redisTemplate.opsForZSet().add(key, riderId, score);
        log.debug("Rider {} added to pool for darkStore {}", riderId, darkStoreId);
    }

    /**
     * Remove rider from pool — when assigned to an order.
     */
    public void removeRiderFromPool(String darkStoreId, String riderId) {
        redisTemplate.opsForZSet().remove(POOL_KEY_PREFIX + darkStoreId, riderId);
        log.debug("Rider {} removed from pool for darkStore {}", riderId, darkStoreId);
    }

    /**
     * Get next untried rider for this order in FIFO order.
     * Iterates sorted set (ascending score) and skips already-tried riders.
     * Returns null if no untried rider available.
     */
    public String getNextUntriedRider(String darkStoreId, UUID orderId) {
        String poolKey  = POOL_KEY_PREFIX + darkStoreId;
        String triedKey = TRIED_KEY_PREFIX + orderId;

        // Fetch all riders in FIFO order (ascending score)
        Set<String> allRiders = redisTemplate.opsForZSet()
                .rangeByScore(poolKey, 0, Double.MAX_VALUE);

        if (allRiders == null || allRiders.isEmpty()) {
            log.info("No riders in pool for darkStore {}", darkStoreId);
            return null;
        }

        for (String riderId : allRiders) {
            Boolean alreadyTried = redisTemplate.opsForSet().isMember(triedKey, riderId);
            if (Boolean.FALSE.equals(alreadyTried)) {
                return riderId;     // first untried rider in FIFO order
            }
        }

        log.info("All {} riders already tried for orderId {}", allRiders.size(), orderId);
        return null;    // all riders exhausted
    }

    // Tried Set

    /**
     * Mark rider as tried for this order.
     * TTL = 30 min — auto cleanup, no manual delete needed.
     */
    public void markRiderAsTried(UUID orderId, String riderId, Duration ttl) {
        String key = TRIED_KEY_PREFIX + orderId;
        redisTemplate.opsForSet().add(key, riderId);
        redisTemplate.expire(key, ttl);
        log.debug("Marked rider {} as tried for orderId {}", riderId, orderId);
    }

    /**
     * Check how many riders are in pool for a dark store.
     * Used to determine if any riders are available before attempting assignment.
     */
    public long getPoolSize(String darkStoreId) {
        Long size = redisTemplate.opsForZSet().size(POOL_KEY_PREFIX + darkStoreId);
        return size != null ? size : 0;
    }
}
