package com.imart.orderservice.temporal.activity;

import com.imart.orderservice.enums.FailureReason;
import com.imart.orderservice.enums.OrderStatus;
import com.imart.orderservice.kafka.event.DeliveryAssignEvent;
import com.imart.orderservice.kafka.event.OrderInitiateEvent;
import io.temporal.activity.ActivityInterface;
import io.temporal.activity.ActivityMethod;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

@ActivityInterface
public interface OrderActivity {

    @ActivityMethod
    void createOrder(String orderId, String workflowId, OrderInitiateEvent event,
                     Map<String, Object> addressSnapshot);

    @ActivityMethod
    void updateStatus(String orderId, OrderStatus status);

    @ActivityMethod
    void updateStatusWithReason(String orderId, OrderStatus status, FailureReason reason);

    @ActivityMethod
    void publishDeliveryAssign(String orderId, String userId, String darkStoreId);
}
