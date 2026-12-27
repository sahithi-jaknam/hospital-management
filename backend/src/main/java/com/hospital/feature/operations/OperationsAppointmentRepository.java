package com.hospital.feature.operations;

import com.hospital.model.Appointment;
import com.hospital.model.AppointmentStatus;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.Optional;

public interface OperationsAppointmentRepository extends JpaRepository<Appointment, Long> {

    /** Locked, so the visit cannot be completed or moved by someone else at the same moment. */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select a from Appointment a where a.id = :id")
    Optional<Appointment> lockById(@Param("id") Long id);

    long countByDoctorIdAndStatusAndDateBetween(
            Long doctorId, AppointmentStatus status, LocalDate from, LocalDate to);

    boolean existsByPatientIdAndStatusAndDateAndStartTimeAndIdNot(
            Long patientId, AppointmentStatus status, LocalDate date, LocalTime startTime, Long id);
}
