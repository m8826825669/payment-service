package com.doctorfinder.payment.entity;

public enum PaymentStatus {
    PENDING,          // Order created, awaiting payment
    CREATED,          // Razorpay order created, waiting for user to pay
    CAPTURED,         // Payment successful and captured
    FAILED,           // Payment failed
    REFUND_INITIATED, // Refund started
    REFUNDED          // Refund completed
}
