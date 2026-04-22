package com.doctorfinder.payment.service.impl;

import com.doctorfinder.payment.dto.request.CreateOrderRequest;
import com.doctorfinder.payment.dto.request.VerifyPaymentRequest;
import com.doctorfinder.payment.dto.response.*;
import com.doctorfinder.payment.entity.Payment;
import com.doctorfinder.payment.entity.PaymentStatus;
import com.doctorfinder.payment.exception.PaymentException;
import com.doctorfinder.payment.kafka.PaymentEventProducer;
import com.doctorfinder.payment.repository.PaymentRepository;
import com.doctorfinder.payment.service.PaymentGateway;
import com.doctorfinder.payment.service.PaymentService;
import lombok.extern.slf4j.Slf4j;
import org.json.JSONObject;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.util.HexFormat;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

@Service
@Slf4j
public class PaymentServiceImpl implements PaymentService {

    private final PaymentRepository paymentRepository;
    private final PaymentGateway paymentGateway;
    private final PaymentEventProducer eventProducer;

    @Value("${razorpay.key-id}")
    private String razorpayKeyId;

    @Value("${razorpay.currency:INR}")
    private String defaultCurrency;

    @Value("${razorpay.webhook-secret}")
    private String webhookSecret;

    public PaymentServiceImpl(PaymentRepository paymentRepository,
                               @Qualifier("razorpay") PaymentGateway paymentGateway,
                               PaymentEventProducer eventProducer) {
        this.paymentRepository = paymentRepository;
        this.paymentGateway = paymentGateway;
        this.eventProducer = eventProducer;
    }

    // ─── Create Order ─────────────────────────────────────────────────────────

    @Override
    @Transactional
    public CreateOrderResponse createOrder(Long userId, CreateOrderRequest request) {
        Optional<Payment> existing = paymentRepository.findByAppointmentId(request.getAppointmentId());
        if (existing.isPresent()) {
            Payment p = existing.get();
            if (p.getStatus() == PaymentStatus.CAPTURED) {
                throw new PaymentException("Payment already completed for this appointment");
            }
            if (p.getRazorpayOrderId() != null && p.getStatus() == PaymentStatus.CREATED) {
                return buildCreateOrderResponse(p);
            }
        }

        OrderResponse gatewayOrder = paymentGateway.createOrder(request);
        long amountInPaise = request.getAmount().multiply(BigDecimal.valueOf(100)).longValue();

        Payment payment = Payment.builder()
                .appointmentId(request.getAppointmentId())
                .userId(request.getPatientId())
                .doctorId(request.getDoctorId())
                .amount(amountInPaise)
                .currency(request.getCurrency())
                .razorpayOrderId(gatewayOrder.getRazorpayOrderId())
                .status(PaymentStatus.CREATED)
                .build();

        paymentRepository.save(payment);
        log.info("Created order {} for appointmentId={}", gatewayOrder.getRazorpayOrderId(), request.getAppointmentId());
        return buildCreateOrderResponse(payment);
    }

    // ─── Create Order from Kafka Event ───────────────────────────────────────

    @Override
    @Transactional
    public void createOrderFromEvent(AppointmentBookedEvent event) {
        if (paymentRepository.findByAppointmentId(event.getAppointmentId()).isPresent()) {
            log.info("Order already exists for appointmentId={}, skipping", event.getAppointmentId());
            return;
        }

        CreateOrderRequest request = new CreateOrderRequest();
        request.setAppointmentId(event.getAppointmentId());
        request.setPatientId(event.getUserId());
        request.setDoctorId(event.getDoctorId());
        request.setAmount(BigDecimal.valueOf(event.getConsultationFee()));
        request.setCurrency(defaultCurrency);

        OrderResponse gatewayOrder = paymentGateway.createOrder(request);
        long amountInPaise = BigDecimal.valueOf(event.getConsultationFee())
                .multiply(BigDecimal.valueOf(100)).longValue();

        Payment payment = Payment.builder()
                .appointmentId(event.getAppointmentId())
                .userId(event.getUserId())
                .doctorId(event.getDoctorId())
                .amount(amountInPaise)
                .currency(defaultCurrency)
                .razorpayOrderId(gatewayOrder.getRazorpayOrderId())
                .status(PaymentStatus.CREATED)
                .build();

        paymentRepository.save(payment);
        log.info("Auto-created order {} from Kafka for appointmentId={}",
                gatewayOrder.getRazorpayOrderId(), event.getAppointmentId());
    }

    // ─── Verify Payment ───────────────────────────────────────────────────────

    @Override
    @Transactional
    public VerificationResponse verifyPayment(Long userId, VerifyPaymentRequest request) {
        Payment payment = paymentRepository.findByAppointmentId(request.appointmentId())
                .orElseThrow(() -> new PaymentException(
                        "No payment record found for appointmentId: " + request.appointmentId()));

        if (payment.getStatus() == PaymentStatus.CAPTURED) {
            throw new PaymentException("Payment already verified for this appointment");
        }

        // Delegate HMAC verification + payment method fetch to gateway
        VerificationResponse gatewayResult = paymentGateway.verifyPayment(request);

        if (!gatewayResult.isVerified()) {
            payment.setStatus(PaymentStatus.FAILED);
            payment.setFailureReason(gatewayResult.getMessage());
            payment.setRazorpayOrderId(request.razorpayOrderId());
            payment.setRazorpayPaymentId(request.razorpayPaymentId());
            paymentRepository.save(payment);

            eventProducer.publishPaymentFailed(PaymentFailedEvent.builder()
                    .appointmentId(payment.getAppointmentId())
                    .userId(payment.getUserId())
                    .doctorId(payment.getDoctorId())
                    .razorpayOrderId(request.razorpayOrderId())
                    .failureReason(gatewayResult.getMessage())
                    .build());

            throw new PaymentException("Payment verification failed: " + gatewayResult.getMessage());
        }

        payment.setRazorpayOrderId(request.razorpayOrderId());
        payment.setRazorpayPaymentId(request.razorpayPaymentId());
        payment.setRazorpaySignature(request.razorpaySignature());
        payment.setStatus(PaymentStatus.CAPTURED);
        paymentRepository.save(payment);

        eventProducer.publishPaymentSuccess(PaymentSuccessEvent.builder()
                .appointmentId(payment.getAppointmentId())
                .userId(payment.getUserId())
                .doctorId(payment.getDoctorId())
                .razorpayOrderId(payment.getRazorpayOrderId())
                .razorpayPaymentId(payment.getRazorpayPaymentId())
                .amountInPaise(payment.getAmount())
                .currency(payment.getCurrency())
                .build());

        log.info("Payment captured for appointmentId={} via {}", payment.getAppointmentId(), gatewayResult.getMethod());

        return VerificationResponse.builder()
                .verified(true)
                .razorpayPaymentId(payment.getRazorpayPaymentId())
                .method(gatewayResult.getMethod())
                .message("Payment verified successfully")
                .appointmentId(payment.getAppointmentId())
                .userId(payment.getUserId())
                .razorpayOrderId(payment.getRazorpayOrderId())
                .amountInPaise(payment.getAmount())
                .amountInRupees(payment.getAmount() / 100.0)
                .currency(payment.getCurrency())
                .status(PaymentStatus.CAPTURED.name())
                .verifiedAt(LocalDateTime.now())
                .build();
    }

    // ─── Webhook (fallback) ───────────────────────────────────────────────────

    @Override
    @Transactional
    public void handleWebhook(String payload, String razorpaySignature) {
        if (!verifyWebhookSignature(payload, razorpaySignature)) {
            log.warn("Invalid Razorpay webhook signature");
            throw new PaymentException("Invalid webhook signature");
        }

        JSONObject json = new JSONObject(payload);
        String event = json.getString("event");
        log.info("Razorpay webhook: event={}", event);

        if ("payment.captured".equals(event)) {
            JSONObject entity = json.getJSONObject("payload").getJSONObject("payment").getJSONObject("entity");
            String orderId   = entity.getString("order_id");
            String paymentId = entity.getString("id");

            paymentRepository.findByRazorpayOrderId(orderId).ifPresent(p -> {
                if (p.getStatus() != PaymentStatus.CAPTURED) {
                    p.setRazorpayPaymentId(paymentId);
                    p.setStatus(PaymentStatus.CAPTURED);
                    paymentRepository.save(p);
                    eventProducer.publishPaymentSuccess(PaymentSuccessEvent.builder()
                            .appointmentId(p.getAppointmentId()).userId(p.getUserId())
                            .doctorId(p.getDoctorId()).razorpayOrderId(orderId)
                            .razorpayPaymentId(paymentId).amountInPaise(p.getAmount())
                            .currency(p.getCurrency()).build());
                }
            });

        } else if ("payment.failed".equals(event)) {
            JSONObject entity = json.getJSONObject("payload").getJSONObject("payment").getJSONObject("entity");
            String orderId   = entity.getString("order_id");
            String errorDesc = entity.optString("error_description", "Payment failed");

            paymentRepository.findByRazorpayOrderId(orderId).ifPresent(p -> {
                if (p.getStatus() != PaymentStatus.FAILED) {
                    p.setStatus(PaymentStatus.FAILED);
                    p.setFailureReason(errorDesc);
                    paymentRepository.save(p);
                    eventProducer.publishPaymentFailed(PaymentFailedEvent.builder()
                            .appointmentId(p.getAppointmentId()).userId(p.getUserId())
                            .doctorId(p.getDoctorId()).razorpayOrderId(orderId)
                            .failureReason(errorDesc).build());
                }
            });
        }
    }

    // ─── Refund ───────────────────────────────────────────────────────────────

    @Override
    @Transactional
    public RefundResponse initiateRefundIfPaid(Long appointmentId) {
        Optional<Payment> optPayment = paymentRepository.findByAppointmentId(appointmentId);
        if (optPayment.isEmpty()) {
            log.info("No payment for appointmentId={}, skipping refund", appointmentId);
            return null;
        }

        Payment payment = optPayment.get();
        if (payment.getStatus() != PaymentStatus.CAPTURED) {
            log.info("Payment appointmentId={} is {} — not eligible for refund", appointmentId, payment.getStatus());
            return null;
        }

        BigDecimal amountInRupees = BigDecimal.valueOf(payment.getAmount()).divide(BigDecimal.valueOf(100));

        RefundResponse gatewayRefund = paymentGateway.refund(
                payment.getRazorpayPaymentId(), amountInRupees, "Appointment cancelled");

        payment.setStatus(PaymentStatus.REFUND_INITIATED);
        payment.setRefundId(gatewayRefund.getRefundId());
        paymentRepository.save(payment);

        eventProducer.publishRefundInitiated(PaymentRefundInitiatedEvent.builder()
                .appointmentId(payment.getAppointmentId()).userId(payment.getUserId())
                .doctorId(payment.getDoctorId()).razorpayPaymentId(payment.getRazorpayPaymentId())
                .refundId(gatewayRefund.getRefundId()).refundAmountInPaise(payment.getAmount())
                .currency(payment.getCurrency()).build());

        log.info("Refund initiated: refundId={} for appointmentId={}", gatewayRefund.getRefundId(), appointmentId);

        return RefundResponse.builder()
                .refundId(gatewayRefund.getRefundId())
                .amount(amountInRupees)
                .status(PaymentStatus.REFUND_INITIATED.name())
                .appointmentId(payment.getAppointmentId())
                .userId(payment.getUserId())
                .razorpayPaymentId(payment.getRazorpayPaymentId())
                .currency(payment.getCurrency())
                .updatedAt(payment.getUpdatedAt())
                .build();
    }

    // ─── Queries ──────────────────────────────────────────────────────────────

    @Override
    public OrderResponse getOrderByAppointmentId(Long appointmentId) {
        Payment payment = paymentRepository.findByAppointmentId(appointmentId)
                .orElseThrow(() -> new PaymentException("No payment found for appointmentId: " + appointmentId));
        return OrderResponse.builder()
                .razorpayOrderId(payment.getRazorpayOrderId())
                .amount(BigDecimal.valueOf(payment.getAmount()).divide(BigDecimal.valueOf(100)))
                .currency(payment.getCurrency())
                .status(payment.getStatus().name())
                .appointmentId(payment.getAppointmentId())
                .userId(payment.getUserId())
                .doctorId(payment.getDoctorId())
                .keyId(razorpayKeyId)
                .createdAt(payment.getCreatedAt())
                .build();
    }

    @Override
    public PaymentResponse getByAppointmentId(Long appointmentId) {
        Payment payment = paymentRepository.findByAppointmentId(appointmentId)
                .orElseThrow(() -> new PaymentException("No payment found for appointmentId: " + appointmentId));
        return toResponse(payment);
    }

    @Override
    public List<PaymentResponse> getMyPayments(Long userId) {
        return paymentRepository.findByUserId(userId).stream().map(this::toResponse).collect(Collectors.toList());
    }

    // ─── Private Helpers ─────────────────────────────────────────────────────

    private boolean verifyWebhookSignature(String payload, String signature) {
        try {
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec(webhookSecret.getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
            return HexFormat.of().formatHex(mac.doFinal(payload.getBytes(StandardCharsets.UTF_8))).equals(signature);
        } catch (Exception e) {
            log.error("Webhook signature error: {}", e.getMessage());
            return false;
        }
    }

    private CreateOrderResponse buildCreateOrderResponse(Payment payment) {
        return CreateOrderResponse.builder()
                .razorpayOrderId(payment.getRazorpayOrderId())
                .appointmentId(payment.getAppointmentId())
                .amountInPaise(payment.getAmount())
                .currency(payment.getCurrency())
                .keyId(razorpayKeyId)
                .status(payment.getStatus().name())
                .build();
    }

    private PaymentResponse toResponse(Payment payment) {
        return PaymentResponse.builder()
                .id(payment.getId()).appointmentId(payment.getAppointmentId())
                .userId(payment.getUserId()).doctorId(payment.getDoctorId())
                .amountInPaise(payment.getAmount()).amountInRupees(payment.getAmount() / 100.0)
                .currency(payment.getCurrency()).razorpayOrderId(payment.getRazorpayOrderId())
                .razorpayPaymentId(payment.getRazorpayPaymentId()).status(payment.getStatus())
                .failureReason(payment.getFailureReason()).refundId(payment.getRefundId())
                .createdAt(payment.getCreatedAt()).updatedAt(payment.getUpdatedAt())
                .build();
    }
}
