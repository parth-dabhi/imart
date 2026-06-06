package com.imart.paymentservice.controller;

import com.imart.paymentservice.dto.VerifyPaymentRequest;
import com.imart.paymentservice.service.PaymentService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.json.JSONObject;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequestMapping("/api/v1/webhooks/razorpay")
@RequiredArgsConstructor
@Slf4j
public class WebhookController {

    // Note: We're not doing full Razorpay webhook signature validation here for brevity.
    // In production, we'd use Utils.verifyWebhookSignature(payload, signature, webhookSecret).
    
    // Instead of using webhook, our clients verify via /api/v1/payments/verify.
    // Webhook is useful as a fallback. 

    @PostMapping
    public ResponseEntity<Void> handleWebhook(
            @RequestBody String payload,
            @RequestHeader(value = "X-Razorpay-Signature", required = false) String signature) {
        
        log.info("Received Razorpay webhook");
        try {
            JSONObject json = new JSONObject(payload);
            String event = json.getString("event");
            
            if ("payment.captured".equals(event)) {
                log.info("Payment captured webhook received");
                // Fallback verification logic could go here
            } else if ("refund.processed".equals(event)) {
                log.info("Refund processed webhook received");
            }
        } catch (Exception e) {
            log.error("Error processing webhook", e);
        }
        
        return ResponseEntity.ok().build();
    }
}
