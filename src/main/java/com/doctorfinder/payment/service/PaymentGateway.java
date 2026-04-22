package com.doctorfinder.payment.service;

import com.doctorfinder.payment.dto.request.CreateOrderRequest;
import com.doctorfinder.payment.dto.request.VerifyPaymentRequest;
import com.doctorfinder.payment.dto.response.OrderResponse;
import com.doctorfinder.payment.dto.response.RefundResponse;
import com.doctorfinder.payment.dto.response.VerificationResponse;

import java.math.BigDecimal;

/**
 * PaymentGateway — abstraction over any payment provider (Razorpay, Stripe, etc.)
 *
 * PaymentServiceImpl depends on this interface, not on RazorpayGateway directly.
 * Swap providers by changing the @Primary or @Qualifier — zero business logic changes.
 */
public interface PaymentGateway {

    /** Create a payment order. Returns order ID + amount + status from the provider. */
    OrderResponse createOrder(CreateOrderRequest request);

    /** Verify payment signature after checkout. Returns verified flag + method used. */
    VerificationResponse verifyPayment(VerifyPaymentRequest request);

    /** Initiate a refund for a captured payment. */
    RefundResponse refund(String paymentId, BigDecimal amount, String reason);

    /** Fetch raw payment status string from provider (e.g. "captured", "failed"). */
    String getPaymentStatus(String paymentId);
}
