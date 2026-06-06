package com.imart.orderservice.kafka;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.imart.orderservice.kafka.event.PaymentFailedEvent;
import com.imart.orderservice.kafka.event.PaymentSuccessEvent;
import com.imart.orderservice.kafka.event.RefundCompletedEvent;
import com.imart.orderservice.temporal.workflow.OrderWorkflow;
import io.temporal.client.WorkflowClient;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
@Slf4j
public class PaymentEventConsumer {

    private final WorkflowClient workflowClient;
    private final ObjectMapper objectMapper;

    @KafkaListener(topics = "payment.success", groupId = "${spring.kafka.consumer.group-id}")
    public void onPaymentSuccess(String message) {
        try {
            PaymentSuccessEvent event = objectMapper.readValue(message, PaymentSuccessEvent.class);
            log.info("Received payment.success for orderId={}", event.orderId());
            OrderWorkflow workflow = workflowClient.newWorkflowStub(OrderWorkflow.class, event.orderId());
            workflow.onPaymentSuccess(event);
        } catch (Exception e) {
            log.error("Failed to process payment.success event", e);
        }
    }

    @KafkaListener(topics = "payment.failed", groupId = "${spring.kafka.consumer.group-id}")
    public void onPaymentFailed(String message) {
        try {
            PaymentFailedEvent event = objectMapper.readValue(message, PaymentFailedEvent.class);
            log.info("Received payment.failed for orderId={}", event.orderId());
            OrderWorkflow workflow = workflowClient.newWorkflowStub(OrderWorkflow.class, event.orderId());
            workflow.onPaymentFailed(event);
        } catch (Exception e) {
            log.error("Failed to process payment.failed event", e);
        }
    }

    @KafkaListener(topics = "refund.completed", groupId = "${spring.kafka.consumer.group-id}")
    public void onRefundCompleted(String message) {
        try {
            RefundCompletedEvent event = objectMapper.readValue(message, RefundCompletedEvent.class);
            log.info("Received refund.completed for orderId={}", event.orderId());
            OrderWorkflow workflow = workflowClient.newWorkflowStub(OrderWorkflow.class, event.orderId());
            workflow.onRefundCompleted(event);
        } catch (Exception e) {
            log.error("Failed to process refund.completed event", e);
        }
    }
}
