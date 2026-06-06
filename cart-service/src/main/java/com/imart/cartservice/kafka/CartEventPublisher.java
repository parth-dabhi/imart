package com.imart.cartservice.kafka;

import com.imart.cartservice.kafka.event.OrderInitiateEvent;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
@Slf4j
public class CartEventPublisher {

    private final KafkaTemplate<String, Object> kafkaTemplate;

    @Value("${kafka.topics.order-initiate}")
    private String orderInitiateTopic;

    public void publishOrderInitiate(OrderInitiateEvent event) {
        log.debug("publishOrderInitiate() - START: User: {}, ItemCount: {}, TotalAmount: {}", 
                event.userId(), event.items().size(), event.totalAmount());
        
        kafkaTemplate.send(orderInitiateTopic, event.userId(), event)
                .whenComplete((result, ex) -> {
                    if (ex != null) {
                        log.error("Failed to publish order.initiate for user: {}, DarkStore: {}, ItemCount: {} - Error: {}", 
                                event.userId(), event.darkStoreId(), event.items().size(), ex.getMessage(), ex);
                    } else {
                        log.info("Published order.initiate successfully - User: {}, DarkStore: {}, ItemCount: {}, TotalAmount: {}, Topic: {}, Partition: {}", 
                                event.userId(), event.darkStoreId(), event.items().size(), event.totalAmount(),
                                result.getRecordMetadata().topic(), result.getRecordMetadata().partition());
                    }
                });
    }
}
