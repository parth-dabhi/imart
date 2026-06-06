package com.imart.orderservice.temporal.workflow;

import com.imart.orderservice.kafka.event.*;
import io.temporal.workflow.SignalMethod;
import io.temporal.workflow.WorkflowInterface;
import io.temporal.workflow.WorkflowMethod;

import java.util.Map;

@WorkflowInterface
public interface OrderWorkflow {

    @WorkflowMethod
    void processOrder(String orderId, OrderInitiateEvent event,
                      Map<String, Object> addressSnapshot);

    // Signal from Delivery Service — rider assigned
    @SignalMethod
    void onDeliveryAssigned(DeliveryAssignedEvent event);

    // Signal from Delivery Service — order delivered
    @SignalMethod
    void onDeliveryCompleted(DeliveryCompletedEvent event);

    @SignalMethod
    void onPaymentSuccess(PaymentSuccessEvent event);

    @SignalMethod
    void onPaymentFailed(PaymentFailedEvent event);

    @SignalMethod
    void onRefundCompleted(RefundCompletedEvent event);

    @SignalMethod
    void onDeliveryFailed(DeliveryFailedEvent event);
}
