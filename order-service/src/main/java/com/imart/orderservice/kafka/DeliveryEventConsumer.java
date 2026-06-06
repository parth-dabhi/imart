package com.imart.orderservice.kafka;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.imart.orderservice.kafka.event.DeliveryAssignedEvent;
import com.imart.orderservice.kafka.event.DeliveryCompletedEvent;
import com.imart.orderservice.kafka.event.DeliveryFailedEvent;
import com.imart.orderservice.temporal.workflow.OrderWorkflow;
import io.temporal.client.WorkflowClient;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
@Slf4j
public class DeliveryEventConsumer {

    private final WorkflowClient workflowClient;
    private final ObjectMapper objectMapper;

    @KafkaListener(topics = "${kafka.topics.delivery-accepted}", groupId = "${spring.kafka.consumer.group-id}")
    public void onDeliveryAccepted(String message) {
        try {
            // Delivery Service sends DeliveryAcceptedEvent, but fields match exactly with DeliveryAssignedEvent
            DeliveryAssignedEvent event = objectMapper.readValue(message, DeliveryAssignedEvent.class);
            log.info("Received delivery.accepted for orderId={}", event.orderId());
            OrderWorkflow workflow = workflowClient.newWorkflowStub(OrderWorkflow.class, event.orderId());
            workflow.onDeliveryAssigned(event);
        } catch (Exception e) {
            log.error("Failed to process delivery.accepted event", e);
        }
    }

    @KafkaListener(topics = "${kafka.topics.delivery-completed}", groupId = "${spring.kafka.consumer.group-id}")
    public void onDeliveryCompleted(String message) {
        try {
            DeliveryCompletedEvent event = objectMapper.readValue(message, DeliveryCompletedEvent.class);
            log.info("Received delivery.completed for orderId={}", event.orderId());
            OrderWorkflow workflow = workflowClient.newWorkflowStub(OrderWorkflow.class, event.orderId());
            workflow.onDeliveryCompleted(event);
        } catch (Exception e) {
            log.error("Failed to process delivery.completed event", e);
        }
    }

    @KafkaListener(topics = "${kafka.topics.delivery-failed}", groupId = "${spring.kafka.consumer.group-id}")
    public void onDeliveryFailed(String message) {
        try {
            DeliveryFailedEvent event = objectMapper.readValue(message, DeliveryFailedEvent.class);
            log.info("Received delivery.failed for orderId={}", event.orderId());
            OrderWorkflow workflow = workflowClient.newWorkflowStub(OrderWorkflow.class, event.orderId());
            workflow.onDeliveryFailed(event);
        } catch (Exception e) {
            log.error("Failed to process delivery.failed event", e);
        }
    }
}
