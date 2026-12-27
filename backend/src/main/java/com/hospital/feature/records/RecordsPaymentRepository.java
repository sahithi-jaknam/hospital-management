package com.hospital.feature.records;

import com.hospital.model.Payment;
import com.hospital.model.PaymentMethod;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

import java.time.LocalDateTime;
import java.util.Optional;

public interface RecordsPaymentRepository extends JpaRepository<Payment, Long> {

    Optional<Payment> findByIdAndAppointmentPatientId(Long id, Long patientId);

    /** Changes the row only while it is still PENDING, so two clicks at once cannot both pay. */
    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query("""
            update Payment p
            set p.status = PAID, p.method = :method, p.transactionRef = :transactionRef, p.paidAt = :paidAt
            where p.id = :id and p.status = PENDING""")
    int markPaid(Long id, PaymentMethod method, String transactionRef, LocalDateTime paidAt);
}
