package com.imart.deliveryservice.service;

import com.imart.deliveryservice.dto.RiderLocationUpdate;
import com.imart.deliveryservice.entity.Delivery;
import com.imart.deliveryservice.repository.DeliveryRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.geo.Point;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Service;

import java.util.UUID;

/**
 * Manages rider live location.
 * Stores in Redis GEO for geo queries.
 * Broadcasts via WebSocket to customer app for live tracking.
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class RiderLocationService {

    private final RedisTemplate<String, String> redisTemplate;
    private final SimpMessagingTemplate messagingTemplate;
    private final DeliveryRepository deliveryRepository;

    private static final String RIDERS_GEO_KEY = "riders:location";

    /**
     * Called by rider app every ~10 seconds while in transit.
     * 1. Updates Redis GEO
     * 2. Finds active delivery for this rider
     * 3. Broadcasts location to customer via WebSocket
     */
    public void updateLocation(String riderId, String orderId, double lat, double lng) {
        // Update Redis GEO
        redisTemplate.opsForGeo()
                .add(RIDERS_GEO_KEY, new Point(lng, lat), riderId);

        log.debug("Updated location for rider {}: [{}, {}]", riderId, lat, lng);

        // Find active delivery to broadcast to correct customer
        broadcastToCustomer(riderId, orderId, lat, lng);
    }

    /**
     * Remove rider location from Redis when they go offline.
     */
    public void removeLocation(String riderId) {
        redisTemplate.opsForGeo().remove(RIDERS_GEO_KEY, riderId);
    }

    private void broadcastToCustomer(String riderId, String orderId, double lat, double lng) {
        // Customer app subscribes to /topic/order/{orderId}/location
        String topic = "/topic/order/" + orderId + "/location";

        RiderLocationUpdate update = new RiderLocationUpdate(
                orderId, riderId, lat, lng
        );

        messagingTemplate.convertAndSend(topic, update);
        log.debug("Broadcast location to {}", topic);
    }
}
