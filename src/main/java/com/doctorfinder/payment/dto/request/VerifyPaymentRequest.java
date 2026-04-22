package com.doctorfinder.payment.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

/**
 * Record so RazorpayGateway can use clean accessor syntax:
 *   request.razorpayOrderId()   instead of request.getRazorpayOrderId()
 *
 * Jakarta validation annotations work on record components from Java 16+.
 */
public record VerifyPaymentRequest(

    @NotNull(message = "Appointment ID is required")
    Long appointmentId,

    @NotBlank(message = "Razorpay order ID is required")
    String razorpayOrderId,

    @NotBlank(message = "Razorpay payment ID is required")
    String razorpayPaymentId,

    @NotBlank(message = "Razorpay signature is required")
    String razorpaySignature

) {}
