package com.doctorfinder.payment.dto.response;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

// ─── Inbound: appointment.cancelled ────────────────────────────────────────────
// Published by appointment-service when appointment is cancelled
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AppointmentCancelledEvent {
    private Long appointmentId;
    private Long userId;
    private Long doctorId;
    private String cancelledBy; // PATIENT or DOCTOR
    private String reason;
}
