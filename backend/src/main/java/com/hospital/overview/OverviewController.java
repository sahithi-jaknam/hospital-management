package com.hospital.overview;

import com.hospital.model.*;
import com.hospital.repository.*;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;
import java.time.LocalTime;
import java.time.YearMonth;
import java.util.*;
import java.util.stream.Stream;

/** Data for the home page. Same shape for every role, limited to what that user may see. */
@RestController
@RequestMapping("/api/overview")
@RequiredArgsConstructor
public class OverviewController {

    private final AppointmentRepository appointments;
    private final DoctorRepository doctors;
    private final UserRepository users;
    private final LeaveRequestRepository leaveRequests;
    private final PaymentRepository payments;
    private final PrescriptionRepository prescriptions;

    public record MonthCount(String month, long count) {
    }

    public record AppointmentRow(Long id, String patientName, String doctorName, String department,
                                 LocalDate date, LocalTime startTime, AppointmentStatus status) {
    }

    public record Overview(Map<String, Long> stats, List<MonthCount> visitsByMonth,
                           List<AppointmentRow> upcoming) {
    }

    @GetMapping
    public Overview overview(@AuthenticationPrincipal User user) {
        LocalDate today = LocalDate.now();
        List<Appointment> visible = visibleTo(user).stream()
                .filter(a -> a.getStatus() != AppointmentStatus.CANCELLED).toList();
        List<Appointment> upcoming = visible.stream()
                .filter(a -> a.getStatus() == AppointmentStatus.BOOKED && !a.getDate().isBefore(today))
                .sorted(Comparator.comparing(Appointment::getDate).thenComparing(Appointment::getStartTime))
                .toList();

        Map<String, Long> stats = new LinkedHashMap<>();
        stats.put("today", visible.stream().filter(a -> a.getDate().equals(today)).count());
        stats.put("upcoming", (long) upcoming.size());
        stats.put("completed", visible.stream().filter(a -> a.getStatus() == AppointmentStatus.COMPLETED).count());
        switch (user.getRole()) {
            case PATIENT -> {
                stats.put("prescriptions", (long) prescriptions
                        .findByAppointmentPatientIdOrderByCreatedAtDesc(user.getId()).size());
                stats.put("pendingPayments", payments
                        .countByAppointmentPatientIdAndStatus(user.getId(), PaymentStatus.PENDING));
            }
            case DOCTOR -> stats.put("patients",
                    visible.stream().map(a -> a.getPatient().getId()).distinct().count());
            case ADMIN -> {
                stats.put("doctors", (long) doctors.findByUserActiveTrue().size());
                stats.put("patients", users.countByRoleAndActiveTrue(Role.PATIENT));
                stats.put("pendingLeave", leaveRequests.countByStatus(LeaveStatus.PENDING));
            }
        }
        return new Overview(stats, visitsByMonth(visible), upcoming.stream().limit(6).map(this::toRow).toList());
    }

    private List<Appointment> visibleTo(User user) {
        return switch (user.getRole()) {
            case PATIENT -> appointments.findByPatientIdOrderByDateDescStartTimeDesc(user.getId());
            case DOCTOR -> doctors.findByUserId(user.getId())
                    .map(d -> appointments.findByDoctorIdOrderByDateDescStartTimeDesc(d.getId()))
                    .orElse(List.of());
            case ADMIN -> appointments.findAll();
        };
    }

    /** Completed visits for the last six months, including months with none. */
    private List<MonthCount> visitsByMonth(List<Appointment> visible) {
        return Stream.iterate(YearMonth.now().minusMonths(5), m -> m.plusMonths(1)).limit(6)
                .map(month -> new MonthCount(month.toString(), visible.stream()
                        .filter(a -> a.getStatus() == AppointmentStatus.COMPLETED)
                        .filter(a -> YearMonth.from(a.getDate()).equals(month)).count()))
                .toList();
    }

    private AppointmentRow toRow(Appointment a) {
        return new AppointmentRow(a.getId(), a.getPatient().getFullName(), a.getDoctor().getUser().getFullName(),
                a.getDoctor().getDepartment(), a.getDate(), a.getStartTime(), a.getStatus());
    }
}
