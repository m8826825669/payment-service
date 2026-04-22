package com.doctorfinder.payment.dto.response;

import com.doctorfinder.payment.entity.PaymentStatus;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class PaymentResponse {
    private Long id;
    private Long appointmentId;
    private Long userId;
    private Long doctorId;
    private Long amountInPaise;
    private Double amountInRupees;
    private String currency;
    private String razorpayOrderId;
    private String razorpayPaymentId;
    private PaymentStatus status;
    private String failureReason;
    private String refundId;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
