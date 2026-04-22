package com.doctorfinder.payment.repository;

import com.doctorfinder.payment.entity.Payment;
import com.doctorfinder.payment.entity.PaymentStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface PaymentRepository extends JpaRepository<Payment, Long> {

    Optional<Payment> findByAppointmentId(Long appointmentId);

    Optional<Payment> findByRazorpayOrderId(String razorpayOrderId);

    List<Payment> findByUserId(Long userId);

    List<Payment> findByDoctorId(Long doctorId);

    List<Payment> findByStatus(PaymentStatus status);

    boolean existsByAppointmentIdAndStatus(Long appointmentId, PaymentStatus status);
}
