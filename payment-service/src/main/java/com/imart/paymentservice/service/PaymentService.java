package com.imart.paymentservice.service;

import com.imart.paymentservice.dto.ProcessPaymentRequest;
import com.imart.paymentservice.dto.ProcessPaymentResponse;
import com.imart.paymentservice.dto.RefundRequest;
import com.imart.paymentservice.dto.VerifyPaymentRequest;
import org.springframework.web.servlet.ModelAndView;

public interface PaymentService {
    ProcessPaymentResponse processPayment(ProcessPaymentRequest request);
    void verifyAndCapturePayment(VerifyPaymentRequest request);
    void refundPayment(RefundRequest request);
    void cancelPayment(java.util.UUID orderId);
    ModelAndView getCheckoutPageModel(java.util.UUID orderId);
}
