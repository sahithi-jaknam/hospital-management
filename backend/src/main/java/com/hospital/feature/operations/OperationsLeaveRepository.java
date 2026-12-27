package com.hospital.feature.operations;

import com.hospital.model.LeaveRequest;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface OperationsLeaveRepository extends JpaRepository<LeaveRequest, Long> {

    /** Only the ID, so the request itself is first read after the lock below and is never stale. */
    @Query("select l.doctor.id from LeaveRequest l where l.id = :id")
    Optional<Long> findDoctorId(@Param("id") Long id);

    /** Locks all of a doctor's requests, so two approvals at once cannot both use the last free day. */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select l from LeaveRequest l where l.doctor.id = :doctorId order by l.id")
    List<LeaveRequest> lockByDoctor(@Param("doctorId") Long doctorId);
}
