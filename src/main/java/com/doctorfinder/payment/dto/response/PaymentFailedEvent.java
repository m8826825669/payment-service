package com.doctorfinder.payment.dto.response;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

// ─── Outbound: payment.failed ──────────────────────────────────────────────────
// Consumed by appointment-service → cancels appointment + releases slot
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class PaymentFailedEvent {
    private Long appointmentId;
    private Long userId;
    private Long doctorId;
    private String razorpayOrderId;
    private String failureReason;
}
