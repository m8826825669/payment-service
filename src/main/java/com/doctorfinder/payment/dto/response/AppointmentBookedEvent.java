package com.doctorfinder.payment.dto.response;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

// ─── Inbound: appointment.booked ───────────────────────────────────────────────
// Published by appointment-service when a new appointment is created
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AppointmentBookedEvent {
    private Long appointmentId;
    private Long userId;
    private Long doctorId;
    private Long slotId;
    private Double consultationFee;   // amount in rupees
    private String patientName;
    private String doctorName;
    private String appointmentDate;
}
