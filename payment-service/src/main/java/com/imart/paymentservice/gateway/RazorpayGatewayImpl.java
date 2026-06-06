package com.imart.paymentservice.gateway;

import com.razorpay.Order;
import com.razorpay.RazorpayClient;
import com.razorpay.RazorpayException;
import com.razorpay.Refund;
import com.razorpay.Utils;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.json.JSONObject;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.UUID;

@Component
@RequiredArgsConstructor
@Slf4j
public class RazorpayGatewayImpl implements PaymentGateway {

    private final RazorpayClient razorpayClient;

    @Value("${razorpay.key-secret}")
    private String keySecret;

    @Override
    public String createOrder(UUID internalOrderId, BigDecimal amount, String currency) {
        try {
            JSONObject orderRequest = new JSONObject();
            // Razorpay expects amount in paise
            long amountInPaise = amount.multiply(new BigDecimal("100")).longValue();
            orderRequest.put("amount", amountInPaise);
            orderRequest.put("currency", currency);
            orderRequest.put("receipt", internalOrderId.toString());

            Order order = razorpayClient.orders.create(orderRequest);
            return order.get("id");
        } catch (RazorpayException e) {
            log.error("Error creating Razorpay order: {}", e.getMessage(), e);
            throw new RuntimeException("Payment Gateway Error: Failed to create order");
        }
    }

    @Override
    public boolean verifyPaymentSignature(String razorpayOrderId, String razorpayPaymentId, String razorpaySignature) {
        try {
            JSONObject options = new JSONObject();
            options.put("razorpay_order_id", razorpayOrderId);
            options.put("razorpay_payment_id", razorpayPaymentId);
            options.put("razorpay_signature", razorpaySignature);

            return Utils.verifyPaymentSignature(options, keySecret);
        } catch (RazorpayException e) {
            log.error("Signature verification failed: {}", e.getMessage());
            return false;
        }
    }

    @Override
    public void capturePayment(String paymentId, BigDecimal amount, String currency) {
        // Typically, auto-capture is enabled in Razorpay dashboard.
        // If we want manual capture, we can do it here.
        // For auto-capture, this might throw if already captured, so we can ignore or check status.
        log.info("Capturing payment {} for amount {}", paymentId, amount);
    }

    @Override
    public String initiateRefund(String paymentId, BigDecimal amount) {
        try {
            JSONObject refundRequest = new JSONObject();
            long amountInPaise = amount.multiply(new BigDecimal("100")).longValue();
            refundRequest.put("amount", amountInPaise);

            Refund refund = razorpayClient.payments.refund(paymentId, refundRequest);
            return refund.get("id");
        } catch (RazorpayException e) {
            log.error("Error initiating Razorpay refund: {}", e.getMessage(), e);
            throw new RuntimeException("Payment Gateway Error: Failed to initiate refund");
        }
    }
}
