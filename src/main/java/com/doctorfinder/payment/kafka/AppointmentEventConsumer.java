package com.doctorfinder.payment.kafka;

import com.doctorfinder.payment.dto.response.AppointmentBookedEvent;
import com.doctorfinder.payment.dto.response.AppointmentCancelledEvent;
import com.doctorfinder.payment.service.PaymentService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
@Slf4j
public class AppointmentEventConsumer {

    private final PaymentService paymentService;

    /**
     * When appointment is booked, automatically create a Razorpay order.
     * Frontend then polls GET /api/payments/by-appointment/{appointmentId}
     * to get the order details and render the Razorpay checkout.
     */
    @KafkaListener(topics = "appointment.booked", groupId = "payment-service-group")
    public void onAppointmentBooked(AppointmentBookedEvent event) {
        log.info("Received appointment.booked for appointmentId={}, userId={}, fee={}",
                event.getAppointmentId(), event.getUserId(), event.getConsultationFee());
        try {
            paymentService.createOrderFromEvent(event);
        } catch (Exception e) {
            log.error("Error processing appointment.booked for appointmentId={}: {}",
                    event.getAppointmentId(), e.getMessage(), e);
        }
    }

    /**
     * When appointment is cancelled, initiate a refund if payment was captured.
     */
    @KafkaListener(topics = "appointment.cancelled", groupId = "payment-service-group")
    public void onAppointmentCancelled(AppointmentCancelledEvent event) {
        log.info("Received appointment.cancelled for appointmentId={}", event.getAppointmentId());
        try {
            paymentService.initiateRefundIfPaid(event.getAppointmentId());
            log.info("Refund processing complete for appointmentId={}", event.getAppointmentId());
        } catch (Exception e) {
            log.error("Error processing appointment.cancelled for appointmentId={}: {}",
                    event.getAppointmentId(), e.getMessage(), e);
        }
    }
}
