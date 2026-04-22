package com.doctorfinder.payment.dto.response;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class RefundResponse {

    // ── Core fields returned from RazorpayGateway.refund() ────────────────────
    private String refundId;
    private BigDecimal amount;        // in rupees
    private String status;            // "processed", "pending" — from Razorpay

    // ── Additional fields populated by PaymentServiceImpl ─────────────────────
    private Long appointmentId;
    private Long userId;
    private String razorpayPaymentId;
    private String currency;
    private LocalDateTime updatedAt;

    /**
     * Compact constructor used by RazorpayGateway.refund():
     *   return new RefundResponse(refund.get("id"), amount, refund.get("status"));
     */
    public RefundResponse(String refundId, BigDecimal amount, String status) {
        this.refundId = refundId;
        this.amount = amount;
        this.status = status;
    }
}

