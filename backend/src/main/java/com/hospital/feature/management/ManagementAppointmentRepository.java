package com.hospital.feature.management;

import com.hospital.model.Appointment;
import com.hospital.model.AppointmentStatus;
import com.hospital.model.PaymentStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

/** Totals for the admin pages, counted by the database instead of loading every appointment. */
public interface ManagementAppointmentRepository extends JpaRepository<Appointment, Long> {

    interface DoctorCount {
        Long getDoctorId();

        long getTotal();
    }

    interface DepartmentRevenue {
        String getDepartment();

        BigDecimal getTotal();
    }

    @Query("""
            select a.doctor.id as doctorId, count(a) as total from Appointment a
            where a.status = :status and a.date between :from and :to
            group by a.doctor.id""")
    List<DoctorCount> countByDoctor(@Param("status") AppointmentStatus status,
                                    @Param("from") LocalDate from, @Param("to") LocalDate to);

    @Query("""
            select d.department as department, sum(p.amount) as total
            from Payment p join p.appointment a join a.doctor d
            where p.status = :status
            group by d.department""")
    List<DepartmentRevenue> revenueByDepartment(@Param("status") PaymentStatus status);
}
