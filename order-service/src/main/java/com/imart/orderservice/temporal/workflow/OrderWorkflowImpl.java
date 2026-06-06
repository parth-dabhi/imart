package com.imart.orderservice.temporal.workflow;

import com.imart.orderservice.enums.FailureReason;
import com.imart.orderservice.enums.OrderStatus;
import com.imart.orderservice.kafka.event.*;
import com.imart.orderservice.temporal.activity.InventoryActivity;
import com.imart.orderservice.temporal.activity.OrderActivity;
import com.imart.orderservice.temporal.activity.PaymentActivity;
import io.temporal.activity.ActivityOptions;
import io.temporal.common.RetryOptions;
import io.temporal.spring.boot.WorkflowImpl;
import io.temporal.workflow.Saga;
import io.temporal.workflow.Workflow;
import lombok.extern.slf4j.Slf4j;

import java.time.Duration;
import java.util.Map;

@WorkflowImpl(taskQueues = "order-task-queue")
@Slf4j
public class OrderWorkflowImpl implements OrderWorkflow {

    // Signal state — set by Delivery Service signals
    private DeliveryAssignedEvent deliveryAssignedEvent = null;
    private DeliveryCompletedEvent deliveryCompletedEvent = null;
    private DeliveryFailedEvent deliveryFailedEvent = null;

    // Signal state — set by Payment Service signals
    private PaymentSuccessEvent paymentSuccessEvent = null;
    private PaymentFailedEvent paymentFailedEvent = null;
    private RefundCompletedEvent refundCompletedEvent = null;

    // Activity stubs with retry policies

    // Inventory — reserve/release/commit stock
    private final InventoryActivity inventoryActivity = Workflow.newActivityStub(
            InventoryActivity.class,
            ActivityOptions.newBuilder()
                    .setStartToCloseTimeout(Duration.ofSeconds(15))
                    .setRetryOptions(RetryOptions.newBuilder()
                            .setMaximumAttempts(3)
                            .setInitialInterval(Duration.ofSeconds(1))
                            .setBackoffCoefficient(2.0)
                            // business failures — don't retry, go to compensation
                            .setDoNotRetry(
                                    "feign.FeignException$Conflict"  // 409 InsufficientStock
                            )
                            .build())
                    .build()
    );

    // Payment — process & refund
    private final PaymentActivity paymentActivity = Workflow.newActivityStub(
            PaymentActivity.class,
            ActivityOptions.newBuilder()
                    .setStartToCloseTimeout(Duration.ofSeconds(30))
                    .setRetryOptions(RetryOptions.newBuilder()
                            .setMaximumAttempts(3)
                            .setInitialInterval(Duration.ofSeconds(2))
                            .setBackoffCoefficient(2.0)
                            .setDoNotRetry(
                                    "feign.FeignException$UnprocessableEntity" // 422 PaymentFailed
                            )
                            .build())
                    .build()
    );

    // Order DB + Kafka publish — must succeed, keep retrying
    private final OrderActivity orderActivity = Workflow.newActivityStub(
            OrderActivity.class,
            ActivityOptions.newBuilder()
                    .setStartToCloseTimeout(Duration.ofSeconds(10))
                    .setRetryOptions(RetryOptions.newBuilder()
                            .setMaximumAttempts(10)
                            .setInitialInterval(Duration.ofMillis(500))
                            .setBackoffCoefficient(1.5)
                            .build())
                    .build()
    );

    // Workflow execution

    @Override
    public void processOrder(String orderId, OrderInitiateEvent event,
                             Map<String, Object> addressSnapshot) {

        log.info("Starting OrderWorkflow for orderId={}", orderId);

        // Saga: compensations are registered after each successful step and
        // executed in LIFO order on any failure — no scattered manual rollback calls.
        Saga saga = new Saga(new Saga.Options.Builder()
                .setParallelCompensation(false)   // run compensations sequentially (LIFO)
                .build());

        try {
            // STEP 1: Persist order to DB
            orderActivity.createOrder(
                    orderId,
                    Workflow.getInfo().getWorkflowId(),
                    event,
                    addressSnapshot
            );

            // STEP 2: Reserve stock
            // If this fails — nothing has changed yet, so no compensation needed.
            // Stock reservation is the first external side-effect.
            inventoryActivity.reserveStock(event.items(), event.darkStoreId());
            orderActivity.updateStatus(orderId, OrderStatus.CONFIRMED);
            log.info("Stock reserved for orderId={}", orderId);

            // Register compensation: if anything fails after this point, release the stock
            saga.addCompensation(() -> {
                log.warn("Compensating: releasing reserved stock for orderId={}", orderId);
                inventoryActivity.releaseStock(event.items(), event.darkStoreId());
            });

            // STEP 3: Process payment
            paymentActivity.processPayment(orderId, event.userId(), event.totalAmount());

            log.info("Waiting 5 minute for payment completion for orderId={}", orderId);
            boolean paymentResolved = Workflow.await(
                    Duration.ofMinutes(5),
                    () -> paymentSuccessEvent != null || paymentFailedEvent != null
            );

            if (!paymentResolved || paymentFailedEvent != null) {
                log.error("Payment failed or timed out for orderId={}", orderId);
                saga.compensate();
                orderActivity.updateStatusWithReason(
                        orderId, OrderStatus.FAILED, FailureReason.PAYMENT_FAILED
                );
                return;
            }

            orderActivity.updateStatus(orderId, OrderStatus.PAID);
            log.info("Payment processed for orderId={}", orderId);

            // Register compensation: if anything fails after this point, refund first (LIFO)
            saga.addCompensation(() -> {
                log.warn("Compensating: refunding payment for orderId={}", orderId);
                paymentActivity.refundPayment(orderId);
            });

            // STEP 4: Publish delivery.assign to Kafka
            orderActivity.publishDeliveryAssign(
                    orderId, event.userId(), event.darkStoreId()
            );

            // STEP 5: Wait for rider assignment (Signal from Delivery Service)
            boolean riderAssigned = Workflow.await(
                    Duration.ofMinutes(10),
                    () -> deliveryAssignedEvent != null || deliveryFailedEvent != null
            );

            if (!riderAssigned) {
                log.error("Delivery assignment timeout for orderId={}", orderId);
                // Trigger saga: refund payment → release stock (LIFO)
                saga.compensate();
                orderActivity.updateStatusWithReason(
                        orderId, OrderStatus.FAILED, FailureReason.DELIVERY_TIMEOUT
                );
                return;
            }

            if (deliveryFailedEvent != null) {
                log.error("Delivery failed during assignment for orderId={}", orderId);
                saga.compensate();
                orderActivity.updateStatusWithReason(
                        orderId, OrderStatus.FAILED, FailureReason.DELIVERY_FAILED
                );
                return;
            }

            orderActivity.updateStatus(orderId, OrderStatus.DISPATCHED);

            logCustomerTrackingLink(orderId, event, addressSnapshot);

            // STEP 6: Wait for delivery completion (Signal from Delivery Service)
            boolean delivered = Workflow.await(
                    Duration.ofMinutes(60),
                    () -> deliveryCompletedEvent != null || deliveryFailedEvent != null
            );

            if (!delivered || deliveryFailedEvent != null) {
                log.error("Delivery completion timeout or failed for orderId={}", orderId);
                // Trigger saga: refund payment → release stock (LIFO)
                saga.compensate();
                orderActivity.updateStatusWithReason(
                        orderId, OrderStatus.FAILED, FailureReason.DELIVERY_FAILED
                );
                return;
            }

            // STEP 7: Commit stock — physical quantity decremented
            inventoryActivity.commitStock(event.items(), event.darkStoreId());
            orderActivity.updateStatus(orderId, OrderStatus.DELIVERED);
            log.info("Order delivered and completed: orderId={}", orderId);

        } catch (Exception e) {
            log.error("OrderWorkflow failed for orderId={}: {}", orderId, e.getMessage());

            // Run all registered compensations in LIFO order automatically
            saga.compensate();

            // Determine failure reason from which step threw
            FailureReason reason = resolveFailureReason(e);
            orderActivity.updateStatusWithReason(orderId, OrderStatus.CANCELLED, reason);
        }
    }

    // Signals

    @Override
    public void onDeliveryAssigned(DeliveryAssignedEvent event) {
        log.info("Signal received: onDeliveryAssigned, riderId={}", event.riderId());
        this.deliveryAssignedEvent = event;
    }

    @Override
    public void onDeliveryCompleted(DeliveryCompletedEvent event) {
        log.info("Signal received: onDeliveryCompleted, orderId={}", event.orderId());
        this.deliveryCompletedEvent = event;
    }

    @Override
    public void onPaymentSuccess(PaymentSuccessEvent event) {
        log.info("Signal received: onPaymentSuccess, orderId={}", event.orderId());
        this.paymentSuccessEvent = event;
    }

    @Override
    public void onPaymentFailed(PaymentFailedEvent event) {
        log.info("Signal received: onPaymentFailed, orderId={}", event.orderId());
        this.paymentFailedEvent = event;
    }

    @Override
    public void onRefundCompleted(RefundCompletedEvent event) {
        log.info("Signal received: onRefundCompleted, orderId={}", event.orderId());
        this.refundCompletedEvent = event;
    }

    @Override
    public void onDeliveryFailed(DeliveryFailedEvent event) {
        log.info("Signal received: onDeliveryFailed, orderId={}", event.orderId());
        this.deliveryFailedEvent = event;
    }

    // Helpers

    private FailureReason resolveFailureReason(Exception e) {
        String msg = e.getClass().getName();
        if (msg.contains("Conflict")) {
            return FailureReason.INSUFFICIENT_STOCK;
        }
        if (msg.contains("UnprocessableEntity")) {
            return FailureReason.PAYMENT_FAILED;
        }
        return FailureReason.PAYMENT_FAILED; // safe default
    }

    private void logCustomerTrackingLink(String orderId, OrderInitiateEvent event, Map<String, Object> addressSnapshot) {
        Object uLat = addressSnapshot.get("latitude");
        Object uLng = addressSnapshot.get("longitude");
        String endCoords = (uLat != null && uLng != null) ? uLat + "," + uLng : "";

        String trackingLink = String.format("http://localhost:8088/customer_tracking.html?orderId=%s&startCoords=%s&endCoords=%s",
                orderId, event.darkStoreId(), endCoords);

        log.info("Rider assigned for orderId={}, riderId={}", orderId, deliveryAssignedEvent.riderId());

        log.info("Customer tracking link: {}", trackingLink);
    }
}
