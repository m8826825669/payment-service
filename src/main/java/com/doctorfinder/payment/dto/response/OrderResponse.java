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
public class OrderResponse {

    // ── Core fields returned from RazorpayGateway ─────────────────────────────
    private String razorpayOrderId;
    private BigDecimal amount;        // in rupees (not paise)
    private String currency;
    private String status;            // "created", "captured" etc. — from Razorpay

    // ── Additional fields populated by PaymentServiceImpl ─────────────────────
    private Long appointmentId;
    private Long userId;
    private Long doctorId;
    private String keyId;             // Razorpay key_id — needed by frontend checkout JS
    private LocalDateTime createdAt;

    /**
     * Compact constructor used by RazorpayGateway.createOrder():
     *   return new OrderResponse(order.get("id"), request.getAmount(), request.getCurrency(), order.get("status"));
     */
    public OrderResponse(String razorpayOrderId, BigDecimal amount, String currency, String status) {
        this.razorpayOrderId = razorpayOrderId;
        this.amount = amount;
        this.currency = currency;
        this.status = status;
    }
}

