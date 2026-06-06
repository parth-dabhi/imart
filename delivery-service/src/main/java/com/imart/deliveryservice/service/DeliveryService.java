package com.imart.deliveryservice.service;

import com.imart.deliveryservice.dto.AcceptOrderResponse;
import com.imart.deliveryservice.dto.DeliveryResponse;
import com.imart.deliveryservice.kafka.event.DeliveryAssignEvent;

public interface DeliveryService {

    // Called by Kafka consumer — starts FIFO assignment
    void initiateAssignment(DeliveryAssignEvent event);

    // Called by scheduler after 60s timeout — try next FIFO rider
    void escalateToNextRider(String orderId);

    // Called by rider — accept order within 60s window
    AcceptOrderResponse acceptOrder(String orderId, String riderId);

    // Rider picked up bag from dark store
    DeliveryResponse markPickedUp(String orderId, String riderId);

    // Rider is in transit to customer
    DeliveryResponse markInTransit(String orderId, String riderId);

    // Rider reached customer location
    DeliveryResponse markReached(String orderId, String riderId);

    // Rider handed order to customer
    DeliveryResponse markDelivered(String orderId, String riderId);

    // Get delivery details
    DeliveryResponse getDelivery(String orderId);
}
