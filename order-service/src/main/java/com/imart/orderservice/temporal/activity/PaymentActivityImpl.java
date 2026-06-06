package com.imart.orderservice.temporal.activity;

import com.imart.orderservice.client.PaymentServiceClient;
import com.imart.orderservice.client.dto.ProcessPaymentRequest;
import com.imart.orderservice.client.dto.RefundRequest;
import io.temporal.spring.boot.ActivityImpl;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.UUID;

@Component
@ActivityImpl(taskQueues = "order-task-queue")
@RequiredArgsConstructor
@Slf4j
public class PaymentActivityImpl implements PaymentActivity {

    private final PaymentServiceClient paymentServiceClient;

    @Override
    public void processPayment(String orderId, String userId, BigDecimal amount) {
        log.info("Processing payment for orderId={}, amount={}", orderId, amount);
        ProcessPaymentRequest request = new ProcessPaymentRequest(
                UUID.fromString(orderId),
                UUID.fromString(userId),
                amount,
                orderId
        );
        var response = paymentServiceClient.processPayment(request);

        log.info("""
                 PAYMENT INITIATED FOR ORDER ID: {}
                 -> CLICK HERE TO PAY: http://localhost:8080/payment-service/api/v1/payments/checkout-page?orderId={}
                """, orderId, orderId
        );
    }

    @Override
    public void refundPayment(String orderId) {
        log.info("Refunding payment for orderId={}", orderId);
        RefundRequest request = new RefundRequest(UUID.fromString(orderId));
        paymentServiceClient.refundPayment(request);
        log.info("Payment refund initiated successfully for orderId={}", orderId);
    }
}
