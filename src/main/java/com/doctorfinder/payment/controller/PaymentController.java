package com.doctorfinder.payment.controller;

import com.doctorfinder.payment.dto.request.CreateOrderRequest;
import com.doctorfinder.payment.dto.request.VerifyPaymentRequest;
import com.doctorfinder.payment.dto.response.CreateOrderResponse;
import com.doctorfinder.payment.dto.response.OrderResponse;
import com.doctorfinder.payment.dto.response.PaymentResponse;
import com.doctorfinder.payment.dto.response.RefundResponse;
import com.doctorfinder.payment.dto.response.VerificationResponse;
import com.doctorfinder.payment.service.PaymentService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/payments")
@RequiredArgsConstructor
@Slf4j
public class PaymentController {

    private final PaymentService paymentService;

    /**
     * POST /api/payments/create-order
     * Creates a Razorpay order for an appointment.
     * Called by frontend before showing the Razorpay checkout modal.
     *
     * Response: { razorpayOrderId, amountInPaise, currency, keyId }
     * Frontend uses keyId + razorpayOrderId to open Razorpay checkout.
     */
    @PostMapping("/create-order")
    public ResponseEntity<CreateOrderResponse> createOrder(
            @Valid @RequestBody CreateOrderRequest request,
            HttpServletRequest httpRequest) {

        Long userId = resolveUserId(httpRequest);
        CreateOrderResponse response = paymentService.createOrder(userId, request);
        return ResponseEntity.ok(response);
    }

    /**
     * POST /api/payments/verify
     * Called by frontend after Razorpay checkout success.
     * Verifies HMAC signature, updates payment status, publishes payment.success.
     */
    @PostMapping("/verify")
    public ResponseEntity<VerificationResponse> verifyPayment(
            @Valid @RequestBody VerifyPaymentRequest request,
            HttpServletRequest httpRequest) {

        Long userId = resolveUserId(httpRequest);
        VerificationResponse response = paymentService.verifyPayment(userId, request);
        return ResponseEntity.ok(response);
    }

    /**
     * GET /api/payments/order/{appointmentId}
     * Returns Razorpay order details (orderId + keyId) needed by frontend to open checkout.
     */
    @GetMapping("/order/{appointmentId}")
    public ResponseEntity<OrderResponse> getOrder(@PathVariable Long appointmentId) {
        return ResponseEntity.ok(paymentService.getOrderByAppointmentId(appointmentId));
    }

    /**
     * GET /api/payments/by-appointment/{appointmentId}
     * Full payment record including status, paymentId, refundId etc.
     */
    @GetMapping("/by-appointment/{appointmentId}")
    public ResponseEntity<PaymentResponse> getByAppointment(@PathVariable Long appointmentId) {
        return ResponseEntity.ok(paymentService.getByAppointmentId(appointmentId));
    }

    /**
     * GET /api/payments/my
     * All payments made by the currently logged-in patient.
     */
    @GetMapping("/my")
    public ResponseEntity<List<PaymentResponse>> getMyPayments(HttpServletRequest httpRequest) {
        Long userId = resolveUserId(httpRequest);
        return ResponseEntity.ok(paymentService.getMyPayments(userId));
    }

    /**
     * POST /api/payments/refund/{appointmentId}
     * Manually trigger refund (admin/doctor). Normally auto-triggered by appointment.cancelled Kafka event.
     */
    @PostMapping("/refund/{appointmentId}")
    @PreAuthorize("hasRole('ADMIN') or hasRole('DOCTOR')")
    public ResponseEntity<RefundResponse> triggerRefund(@PathVariable Long appointmentId) {
        RefundResponse response = paymentService.initiateRefundIfPaid(appointmentId);
        if (response == null) {
            return ResponseEntity.ok().build(); // no payment or not captured — nothing to refund
        }
        return ResponseEntity.ok(response);
    }

    /**
     * POST /api/payments/webhook
     * Razorpay webhook endpoint — no JWT auth (Razorpay calls this directly).
     * Secured by Razorpay-Signature header verification instead.
     */
    @PostMapping("/webhook")
    public ResponseEntity<String> handleWebhook(
            @RequestBody String payload,
            @RequestHeader(value = "X-Razorpay-Signature", required = false) String signature) {

        log.info("Razorpay webhook received");
        paymentService.handleWebhook(payload, signature);
        return ResponseEntity.ok("OK");
    }

    // ─── Same resolveUserId pattern as auth-service and doctor-service ────────
    private Long resolveUserId(HttpServletRequest request) {
        // Check X-User-Id header first (set by API Gateway in production)
        String headerUserId = request.getHeader("X-User-Id");
        if (headerUserId != null && !headerUserId.isBlank()) {
            try {
                return Long.parseLong(headerUserId);
            } catch (NumberFormatException ignored) {}
        }
        // Fall back to request attribute set by JwtAuthFilter
        Object attrUserId = request.getAttribute("userId");
        if (attrUserId instanceof Long l) return l;
        if (attrUserId instanceof Integer i) return i.longValue();

        throw new RuntimeException("Unable to resolve userId from request");
    }
}
