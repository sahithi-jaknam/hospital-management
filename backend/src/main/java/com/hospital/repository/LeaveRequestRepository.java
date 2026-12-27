package com.hospital.repository;

import com.hospital.model.LeaveStatus;
import com.hospital.model.LeaveRequest;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface LeaveRequestRepository extends JpaRepository<LeaveRequest, Long> {

    List<LeaveRequest> findByDoctorIdOrderByStartDateDesc(Long doctorId);

    List<LeaveRequest> findByStatusOrderByStartDate(LeaveStatus status);

    List<LeaveRequest> findByDoctorIdAndStatus(Long doctorId, LeaveStatus status);

    long countByStatus(LeaveStatus status);
}
