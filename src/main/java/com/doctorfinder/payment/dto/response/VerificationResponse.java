package com.doctorfinder.payment.dto.response;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class VerificationResponse {

    // ── Core fields returned from RazorpayGateway.verifyPayment() ─────────────
    private boolean verified;
    private String razorpayPaymentId;
    private String method;            // "card", "upi", "netbanking", "wallet"
    private String message;           // "Payment verified" or rejection reason

    // ── Additional fields populated by PaymentServiceImpl ─────────────────────
    private Long appointmentId;
    private Long userId;
    private String razorpayOrderId;
    private Long amountInPaise;
    private Double amountInRupees;
    private String currency;
    private String status;
    private LocalDateTime verifiedAt;

    /**
     * Compact constructor used by RazorpayGateway.verifyPayment():
     *   return new VerificationResponse(true,  paymentId, method, "Payment verified");
     *   return new VerificationResponse(false, null,      null,   "Signature mismatch...");
     */
    public VerificationResponse(boolean verified, String razorpayPaymentId, String method, String message) {
        this.verified = verified;
        this.razorpayPaymentId = razorpayPaymentId;
        this.method = method;
        this.message = message;
    }
}

