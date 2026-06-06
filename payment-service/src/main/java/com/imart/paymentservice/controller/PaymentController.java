package com.imart.paymentservice.controller;

import com.imart.paymentservice.dto.ProcessPaymentRequest;
import com.imart.paymentservice.dto.ProcessPaymentResponse;
import com.imart.paymentservice.dto.RefundRequest;
import com.imart.paymentservice.dto.VerifyPaymentRequest;
import com.imart.paymentservice.service.PaymentService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.ModelAndView;

import java.util.UUID;

@RestController
@RequestMapping("/api/v1/payments")
@RequiredArgsConstructor
public class PaymentController {

    private final PaymentService paymentService;

    @PostMapping("/process")
    public ResponseEntity<ProcessPaymentResponse> processPayment(@Valid @RequestBody ProcessPaymentRequest request) {
        return ResponseEntity.ok(paymentService.processPayment(request));
    }

    @PostMapping("/verify")
    public ResponseEntity<Void> verifyPayment(@Valid @RequestBody VerifyPaymentRequest request) {
        paymentService.verifyAndCapturePayment(request);
        return ResponseEntity.ok().build();
    }

    @PostMapping("/refund")
    public ResponseEntity<Void> refundPayment(@Valid @RequestBody RefundRequest request) {
        paymentService.refundPayment(request);
        return ResponseEntity.ok().build();
    }

    @PostMapping("/cancel")
    public ResponseEntity<Void> cancelPayment(@RequestParam UUID orderId) {
        paymentService.cancelPayment(orderId);
        return ResponseEntity.ok().build();
    }

    @GetMapping(value = "/checkout-page")
    public ModelAndView getCheckoutPage(@RequestParam UUID orderId) {
        return paymentService.getCheckoutPageModel(orderId);
    }
}
