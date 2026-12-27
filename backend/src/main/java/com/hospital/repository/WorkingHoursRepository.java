package com.hospital.repository;

import com.hospital.model.WorkingHours;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.DayOfWeek;
import java.util.List;
import java.util.Optional;

public interface WorkingHoursRepository extends JpaRepository<WorkingHours, Long> {

    List<WorkingHours> findByDoctorId(Long doctorId);

    Optional<WorkingHours> findByDoctorIdAndDayOfWeek(Long doctorId, DayOfWeek dayOfWeek);
}
