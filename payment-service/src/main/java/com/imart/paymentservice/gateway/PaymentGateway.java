package com.imart.paymentservice.gateway;

import java.math.BigDecimal;
import java.util.UUID;

public interface PaymentGateway {
    String createOrder(UUID internalOrderId, BigDecimal amount, String currency);
    boolean verifyPaymentSignature(String orderId, String paymentId, String signature);
    void capturePayment(String paymentId, BigDecimal amount, String currency);
    String initiateRefund(String paymentId, BigDecimal amount);
}
