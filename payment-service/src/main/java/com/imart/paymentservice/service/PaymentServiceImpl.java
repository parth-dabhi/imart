package com.imart.paymentservice.service;

import com.imart.paymentservice.dto.ProcessPaymentRequest;
import com.imart.paymentservice.dto.ProcessPaymentResponse;
import com.imart.paymentservice.dto.RefundRequest;
import com.imart.paymentservice.dto.VerifyPaymentRequest;
import com.imart.paymentservice.entity.Payment;
import com.imart.paymentservice.entity.Refund;
import com.imart.paymentservice.enums.PaymentStatus;
import com.imart.paymentservice.enums.RefundStatus;
import com.imart.paymentservice.gateway.PaymentGateway;
import com.imart.paymentservice.kafka.event.PaymentFailedEvent;
import com.imart.paymentservice.kafka.event.PaymentSuccessEvent;
import com.imart.paymentservice.kafka.event.RefundCompletedEvent;
import com.imart.paymentservice.repository.PaymentRepository;
import com.imart.paymentservice.repository.RefundRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.servlet.ModelAndView;

import java.math.BigDecimal;
import java.util.Optional;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Slf4j
public class PaymentServiceImpl implements PaymentService {

    private final PaymentRepository paymentRepository;
    private final RefundRepository refundRepository;
    private final PaymentGateway paymentGateway;
    private final KafkaTemplate<String, Object> kafkaTemplate;

    @Value("${kafka.topics.payment-success}")
    private String paymentSuccessTopic;

    @Value("${kafka.topics.payment-failed}")
    private String paymentFailedTopic;

    @Value("${kafka.topics.refund-completed}")
    private String refundCompletedTopic;

    @Value("${razorpay.key-id}")
    private String razorpayKeyId;

    @Override
    @Transactional
    public ProcessPaymentResponse processPayment(ProcessPaymentRequest request) {
        log.info("Processing payment for orderId: {}, idempotencyKey: {}", request.orderId(), request.idempotencyKey());

        Optional<Payment> existingPaymentOpt = paymentRepository.findByIdempotencyKey(request.idempotencyKey());

        if (existingPaymentOpt.isPresent()) {
            Payment p = existingPaymentOpt.get();
            if (p.getStatus() == PaymentStatus.CAPTURED) {
                return new ProcessPaymentResponse(p.getGatewayOrderId(), p.getStatus());
            }
            if (p.getStatus() == PaymentStatus.FAILED) {
                throw new RuntimeException("Payment already failed previously");
            }
            // If CREATED or AUTHORIZED, return existing order id
            return new ProcessPaymentResponse(p.getGatewayOrderId(), p.getStatus());
        }

        Payment payment = Payment.builder()
                .orderId(request.orderId())
                .userId(request.userId())
                .amount(request.amount())
                .idempotencyKey(request.idempotencyKey())
                .status(PaymentStatus.CREATED)
                .build();
        
        paymentRepository.save(payment);

        try {
            String gatewayOrderId = paymentGateway.createOrder(payment.getOrderId(), payment.getAmount(), payment.getCurrency());
            payment.setGatewayOrderId(gatewayOrderId);
            payment.setStatus(PaymentStatus.AUTHORIZED);
            paymentRepository.save(payment);
            return new ProcessPaymentResponse(gatewayOrderId, PaymentStatus.AUTHORIZED);
        } catch (Exception e) {
            payment.setStatus(PaymentStatus.FAILED);
            payment.setFailureReason(e.getMessage());
            paymentRepository.save(payment);
            kafkaTemplate.send(paymentFailedTopic, payment.getOrderId().toString(), new PaymentFailedEvent(payment.getOrderId().toString(), e.getMessage()));
            throw new RuntimeException("Failed to initialize payment", e);
        }
    }

    @Override
    @Transactional
    public void verifyAndCapturePayment(VerifyPaymentRequest request) {
        log.info("Verifying payment for orderId: {}", request.orderId());

        Payment payment = paymentRepository.findByGatewayOrderId(request.razorpayOrderId())
                .orElseThrow(() -> new RuntimeException("Payment not found for gateway order ID"));

        if (payment.getStatus() == PaymentStatus.CAPTURED) {
            log.info("Payment already captured for orderId: {}", request.orderId());
            return;
        }

        boolean isValid = paymentGateway.verifyPaymentSignature(
                request.razorpayOrderId(), 
                request.razorpayPaymentId(), 
                request.razorpaySignature()
        );

        if (!isValid) {
            payment.setStatus(PaymentStatus.FAILED);
            payment.setFailureReason("Signature verification failed");
            paymentRepository.save(payment);
            kafkaTemplate.send(paymentFailedTopic, payment.getOrderId().toString(), new PaymentFailedEvent(payment.getOrderId().toString(), "Signature verification failed"));
            throw new RuntimeException("Invalid payment signature");
        }

        payment.setGatewayPaymentId(request.razorpayPaymentId());
        payment.setGatewaySignature(request.razorpaySignature());
        payment.setStatus(PaymentStatus.CAPTURED);
        paymentRepository.save(payment);

        // Publish async event to order-service
        kafkaTemplate.send(paymentSuccessTopic, payment.getOrderId().toString(), 
                new PaymentSuccessEvent(payment.getOrderId().toString(), payment.getGatewayPaymentId(), payment.getAmount()));
        log.info("Payment captured successfully for orderId: {}", request.orderId());
    }

    @Override
    @Transactional
    public void refundPayment(RefundRequest request) {
        log.info("Refunding payment for orderId: {}", request.orderId());

        Payment payment = paymentRepository.findByOrderId(request.orderId())
                .orElseThrow(() -> new RuntimeException("Payment not found for orderId"));

        if (payment.getStatus() != PaymentStatus.CAPTURED) {
            log.warn("Cannot refund payment that is not captured. Current status: {}", payment.getStatus());
            return;
        }

        Optional<Refund> existingRefund = refundRepository.findByPaymentId(payment.getId());
        if (existingRefund.isPresent() && existingRefund.get().getStatus() == RefundStatus.PROCESSED) {
            log.info("Refund already processed for orderId: {}", request.orderId());
            return;
        }

        Refund refund = Refund.builder()
                .paymentId(payment.getId())
                .orderId(payment.getOrderId())
                .amount(payment.getAmount())
                .status(RefundStatus.INITIATED)
                .build();
        
        refundRepository.save(refund);

        try {
            String refundId = paymentGateway.initiateRefund(payment.getGatewayPaymentId(), payment.getAmount());
            refund.setGatewayRefundId(refundId);
            refund.setStatus(RefundStatus.PROCESSED);
            refundRepository.save(refund);

            payment.setStatus(PaymentStatus.REFUNDED);
            paymentRepository.save(payment);

            kafkaTemplate.send(refundCompletedTopic, payment.getOrderId().toString(), 
                    new RefundCompletedEvent(payment.getOrderId().toString(), payment.getGatewayPaymentId()));
            log.info("Refund processed successfully for orderId: {}", request.orderId());
        } catch (Exception e) {
            refund.setStatus(RefundStatus.FAILED);
            refund.setReason(e.getMessage());
            refundRepository.save(refund);
            log.error("Refund failed for orderId: {}", request.orderId(), e);
            throw new RuntimeException("Refund processing failed", e);
        }
    }

    @Override
    @Transactional(readOnly = true)
    public ModelAndView getCheckoutPageModel(UUID orderId) {
        Payment payment = paymentRepository.findByOrderId(orderId)
                .orElseThrow(() -> new RuntimeException("Payment not found for orderId: " + orderId));

        ModelAndView mav = new ModelAndView();

        if (payment.getStatus() == PaymentStatus.CAPTURED) {
            mav.setViewName("already-paid");
            return mav;
        }

        mav.setViewName("checkout");
        mav.addObject("orderId", orderId.toString());
        mav.addObject("amount", payment.getAmount());
        mav.addObject("razorpayKeyId", razorpayKeyId);
        mav.addObject("amountPaise", payment.getAmount().multiply(new BigDecimal("100")).longValue());
        mav.addObject("gatewayOrderId", payment.getGatewayOrderId());
        
        return mav;
    }

    @Override
    @Transactional
    public void cancelPayment(UUID orderId) {
        log.info("Cancelling payment for orderId: {}", orderId);
        Payment payment = paymentRepository.findByOrderId(orderId)
                .orElseThrow(() -> new RuntimeException("Payment not found for orderId"));

        if (payment.getStatus() == PaymentStatus.CAPTURED || payment.getStatus() == PaymentStatus.FAILED) {
            log.info("Payment cannot be cancelled (status is {}) for orderId: {}", payment.getStatus(), orderId);
            return;
        }

        payment.setStatus(PaymentStatus.FAILED);
        payment.setFailureReason("User cancelled the payment process");
        paymentRepository.save(payment);

        kafkaTemplate.send(paymentFailedTopic, payment.getOrderId().toString(), 
                new PaymentFailedEvent(payment.getOrderId().toString(), "User cancelled the payment process"));
        log.info("Payment cancelled successfully for orderId: {}", orderId);
    }
}
