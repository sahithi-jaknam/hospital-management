package com.hospital.repository;

import com.hospital.model.PaymentStatus;
import com.hospital.model.Payment;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface PaymentRepository extends JpaRepository<Payment, Long> {

    Optional<Payment> findByAppointmentId(Long appointmentId);

    List<Payment> findByAppointmentPatientIdOrderByAppointmentDateDesc(Long patientId);

    long countByAppointmentPatientIdAndStatus(Long patientId, PaymentStatus status);
}
