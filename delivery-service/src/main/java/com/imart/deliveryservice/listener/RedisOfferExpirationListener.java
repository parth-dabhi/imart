package com.imart.deliveryservice.listener;

import com.imart.deliveryservice.service.DeliveryService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.annotation.Lazy;
import org.springframework.data.redis.connection.Message;
import org.springframework.data.redis.connection.MessageListener;
import org.springframework.stereotype.Component;

import java.nio.charset.StandardCharsets;

@Component
@Slf4j
public class RedisOfferExpirationListener implements MessageListener {

    private final DeliveryService deliveryService;

    public RedisOfferExpirationListener(@Lazy DeliveryService deliveryService) {
        this.deliveryService = deliveryService;
    }

    @Override
    public void onMessage(Message message, byte[] pattern) {
        try {
            String expiredKey = new String(message.getBody(), StandardCharsets.UTF_8);
            log.debug("Received Redis expiration event for key: {}", expiredKey);

            if (expiredKey.startsWith("offer:")) {
                String orderId = expiredKey.substring("offer:".length());
                log.info("Offer expired for orderId={}, triggering escalation", orderId);
                deliveryService.escalateToNextRider(orderId);
            }
        } catch (Exception e) {
            log.error("Error handling Redis key expiration event", e);
        }
    }
}
