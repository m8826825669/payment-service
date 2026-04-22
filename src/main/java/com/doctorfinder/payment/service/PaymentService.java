package com.doctorfinder.payment.service;

import com.doctorfinder.payment.dto.request.CreateOrderRequest;
import com.doctorfinder.payment.dto.request.VerifyPaymentRequest;
import com.doctorfinder.payment.dto.request.WebhookRequest;
import com.doctorfinder.payment.dto.response.AppointmentBookedEvent;
import com.doctorfinder.payment.dto.response.CreateOrderResponse;
import com.doctorfinder.payment.dto.response.OrderResponse;
import com.doctorfinder.payment.dto.response.PaymentResponse;
import com.doctorfinder.payment.dto.response.RefundResponse;
import com.doctorfinder.payment.dto.response.VerificationResponse;

import java.util.List;

public interface PaymentService {

    // Called by frontend to create a Razorpay order
    CreateOrderResponse createOrder(Long userId, CreateOrderRequest request);

    // Called by Kafka consumer when appointment.booked is received
    void createOrderFromEvent(AppointmentBookedEvent event);

    // Called by frontend after Razorpay checkout success — verifies HMAC signature
    VerificationResponse verifyPayment(Long userId, VerifyPaymentRequest request);

    // Called by Razorpay webhook (fallback / server-side verification)
    void handleWebhook(String payload, String razorpaySignature);

    // Fetch full order details for an appointment (used by frontend before checkout)
    OrderResponse getOrderByAppointmentId(Long appointmentId);

    // Fetch payment details by appointment
    PaymentResponse getByAppointmentId(Long appointmentId);

    // Fetch all payments for a user
    List<PaymentResponse> getMyPayments(Long userId);

    // Initiate refund — called internally when appointment.cancelled is received
    RefundResponse initiateRefundIfPaid(Long appointmentId);
}
