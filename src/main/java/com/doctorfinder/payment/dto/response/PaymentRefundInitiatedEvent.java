package com.doctorfinder.payment.dto.response;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

// ─── Outbound: payment.refund.initiated ────────────────────────────────────────
// Consumed by notification-service → sends refund email to patient
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class PaymentRefundInitiatedEvent {
    private Long appointmentId;
    private Long userId;
    private Long doctorId;
    private String razorpayPaymentId;
    private String refundId;
    private Long refundAmountInPaise;
    private String currency;
}
