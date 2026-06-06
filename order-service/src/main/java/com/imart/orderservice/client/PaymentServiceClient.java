package com.imart.orderservice.client;

import com.imart.orderservice.client.dto.ProcessPaymentRequest;
import com.imart.orderservice.client.dto.ProcessPaymentResponse;
import com.imart.orderservice.client.dto.RefundRequest;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;

@FeignClient(name = "payment-service")
public interface PaymentServiceClient {

    @PostMapping("/api/v1/payments/process")
    ProcessPaymentResponse processPayment(@RequestBody ProcessPaymentRequest request);

    @PostMapping("/api/v1/payments/refund")
    void refundPayment(@RequestBody RefundRequest request);
}
