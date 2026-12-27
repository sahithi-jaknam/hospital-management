package com.hospital.repository;

import com.hospital.model.AppointmentStatus;
import com.hospital.model.Appointment;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

public interface AppointmentRepository extends JpaRepository<Appointment, Long> {

    List<Appointment> findByPatientIdOrderByDateDescStartTimeDesc(Long patientId);

    List<Appointment> findByDoctorIdOrderByDateDescStartTimeDesc(Long doctorId);

    List<Appointment> findByDoctorIdAndDateOrderByStartTime(Long doctorId, LocalDate date);

    List<Appointment> findByDateBetweenOrderByDateAscStartTimeAsc(LocalDate from, LocalDate to);

    boolean existsByDoctorIdAndDateAndStartTimeAndStatusNot(
            Long doctorId, LocalDate date, LocalTime startTime, AppointmentStatus status);
}
