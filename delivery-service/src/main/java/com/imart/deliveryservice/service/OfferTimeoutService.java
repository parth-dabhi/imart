package com.imart.deliveryservice.service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Service;

import java.time.Duration;

@Service
@RequiredArgsConstructor
@Slf4j
public class OfferTimeoutService {

    private final RedisTemplate<String, String> redisTemplate;
    private final ObjectMapper objectMapper;

    private static final String KEY_PREFIX = "offer:";

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    public static class OfferDetails {
        private String riderId;
        private int attempt;
    }

    /**
     * Create or update Redis offer key with a TTL.
     */
    public void createOffer(String orderId, String riderId, int attempt, int timeoutSeconds) {
        String key = KEY_PREFIX + orderId;
        OfferDetails details = new OfferDetails(riderId, attempt);
        try {
            String valueJson = objectMapper.writeValueAsString(details);
            redisTemplate.opsForValue().set(key, valueJson, Duration.ofSeconds(timeoutSeconds));
            log.info("Created Redis offer key {} with TTL {}s: {}", key, timeoutSeconds, valueJson);
        } catch (JsonProcessingException e) {
            log.error("Failed to serialize OfferDetails for orderId={}", orderId, e);
            throw new RuntimeException("Serialization failed for OfferDetails", e);
        }
    }

    /**
     * Delete offer key on acceptance.
     */
    public boolean deleteOffer(String orderId) {
        String key = KEY_PREFIX + orderId;
        Boolean deleted = redisTemplate.delete(key);
        log.info("Deleted Redis offer key {}: {}", key, deleted);
        return Boolean.TRUE.equals(deleted);
    }

    /**
     * Check whether an offer is still active.
     */
    public boolean isOfferActive(String orderId) {
        String key = KEY_PREFIX + orderId;
        Boolean hasKey = redisTemplate.hasKey(key);
        log.debug("Checking if Redis offer key {} exists: {}", key, hasKey);
        return Boolean.TRUE.equals(hasKey);
    }

    /**
     * Retrieve details of active offer.
     */
    public OfferDetails getOfferDetails(String orderId) {
        String key = KEY_PREFIX + orderId;
        String json = redisTemplate.opsForValue().get(key);
        if (json == null) {
            return null;
        }
        try {
            return objectMapper.readValue(json, OfferDetails.class);
        } catch (JsonProcessingException e) {
            log.error("Failed to deserialize OfferDetails for orderId={}", orderId, e);
            return null;
        }
    }
}
