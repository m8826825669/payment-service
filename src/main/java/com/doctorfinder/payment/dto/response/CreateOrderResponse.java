package com.doctorfinder.payment.dto.response;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CreateOrderResponse {
    private String razorpayOrderId;
    private Long appointmentId;
    private Long amountInPaise;
    private String currency;
    private String keyId;           // Razorpay key_id — needed by frontend checkout
    private String status;
}
