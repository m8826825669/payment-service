package com.doctorfinder.payment.kafka;

import com.doctorfinder.payment.dto.response.PaymentFailedEvent;
import com.doctorfinder.payment.dto.response.PaymentRefundInitiatedEvent;
import com.doctorfinder.payment.dto.response.PaymentSuccessEvent;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
@Slf4j
public class PaymentEventProducer {

    private static final String PAYMENT_SUCCESS         = "payment.success";
    private static final String PAYMENT_FAILED          = "payment.failed";
    private static final String PAYMENT_REFUND_INITIATED = "payment.refund.initiated";

    private final KafkaTemplate<String, Object> kafkaTemplate;

    public void publishPaymentSuccess(PaymentSuccessEvent event) {
        try {
            kafkaTemplate.send(PAYMENT_SUCCESS, String.valueOf(event.getAppointmentId()), event);
            log.info("Published payment.success for appointmentId={}", event.getAppointmentId());
        } catch (Exception e) {
            log.error("Failed to publish payment.success for appointmentId={}: {}",
                    event.getAppointmentId(), e.getMessage());
        }
    }

    public void publishPaymentFailed(PaymentFailedEvent event) {
        try {
            kafkaTemplate.send(PAYMENT_FAILED, String.valueOf(event.getAppointmentId()), event);
            log.info("Published payment.failed for appointmentId={}", event.getAppointmentId());
        } catch (Exception e) {
            log.error("Failed to publish payment.failed for appointmentId={}: {}",
                    event.getAppointmentId(), e.getMessage());
        }
    }

    public void publishRefundInitiated(PaymentRefundInitiatedEvent event) {
        try {
            kafkaTemplate.send(PAYMENT_REFUND_INITIATED, String.valueOf(event.getAppointmentId()), event);
            log.info("Published payment.refund.initiated for appointmentId={}", event.getAppointmentId());
        } catch (Exception e) {
            log.error("Failed to publish payment.refund.initiated for appointmentId={}: {}",
                    event.getAppointmentId(), e.getMessage());
        }
    }
}
