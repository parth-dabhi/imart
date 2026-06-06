package com.imart.orderservice.temporal.activity;

import io.temporal.activity.ActivityInterface;
import io.temporal.activity.ActivityMethod;

import java.math.BigDecimal;
import java.util.UUID;

@ActivityInterface
public interface PaymentActivity {

    @ActivityMethod
    void processPayment(String orderId, String userId, BigDecimal amount);

    @ActivityMethod
    void refundPayment(String orderId);
}
