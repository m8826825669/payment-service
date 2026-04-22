package com.doctorfinder.payment.dto.response;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

// ─── Outbound: payment.success ─────────────────────────────────────────────────
// Consumed by appointment-service → confirms appointment
//              notification-service → sends confirmation email
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class PaymentSuccessEvent {
    private Long appointmentId;
    private Long userId;
    private Long doctorId;
    private String razorpayOrderId;
    private String razorpayPaymentId;
    private Long amountInPaise;
    private String currency;
}
