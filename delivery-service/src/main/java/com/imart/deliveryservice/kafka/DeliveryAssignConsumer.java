package com.imart.deliveryservice.kafka;

import com.imart.deliveryservice.kafka.event.DeliveryAssignEvent;
import com.imart.deliveryservice.service.DeliveryService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
@Slf4j
public class DeliveryAssignConsumer {

    private final DeliveryService deliveryService;

    /**
     * Consumes delivery.assign from Order Service.
     * Triggers FIFO rider assignment.
     */
    @KafkaListener(
            topics = "${kafka.topics.delivery-assign}",
            groupId = "${spring.kafka.consumer.group-id}",
            containerFactory = "deliveryAssignListenerFactory"
    )
    public void onDeliveryAssign(DeliveryAssignEvent event) {
        log.info("Received delivery.assign for orderId={}, darkStoreId={}",
                event.orderId(), event.darkStoreId());
        deliveryService.initiateAssignment(event);
    }
}
