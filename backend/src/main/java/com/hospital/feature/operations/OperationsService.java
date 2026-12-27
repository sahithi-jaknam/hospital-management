package com.hospital.feature.operations;

import com.hospital.feature.booking.AvailabilityService;
import com.hospital.feature.operations.OperationsDtos.*;
import com.hospital.model.Appointment;
import com.hospital.model.AppointmentStatus;
import com.hospital.model.LeaveRequest;
import com.hospital.model.LeaveStatus;
import com.hospital.repository.AppointmentRepository;
import com.hospital.repository.LeaveRequestRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDate;
import java.time.LocalTime;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Locale;

@Service
@RequiredArgsConstructor
public class OperationsService {

    static final int MAX_LEAVE_DAYS_PER_MONTH = 2;

    /** Stands in for "no end date". */
    private static final LocalDate LATEST = LocalDate.of(9999, 12, 31);
    private static final DateTimeFormatter MONTH_NAME = DateTimeFormatter.ofPattern("MMMM yyyy", Locale.ENGLISH);

    private final LeaveRequestRepository leaveRequests;
    private final OperationsLeaveRepository leaveLocks;
    private final AppointmentRepository appointments;
    private final OperationsAppointmentRepository operationsAppointments;
    private final AvailabilityService availability;

    // ---- Leave ----

    /** One status: soonest first. All of them: latest first, because most are in the past. */
    @Transactional(readOnly = true)
    public List<LeaveResponse> leaveRequests(LeaveStatus status) {
        List<LeaveRequest> found = status != null
                ? leaveRequests.findByStatusOrderByStartDate(status)
                : leaveRequests.findAll(Sort.by(Sort.Direction.DESC, "startDate"));
        return found.stream().map(this::respond).toList();
    }

    @Transactional
    public LeaveResponse approve(Long id, String adminNote) {
        List<LeaveRequest> ofDoctor = lockRequestsOfSameDoctor(id);
        LeaveRequest leave = pending(ofDoctor, id);
        requireWithinMonthlyLimit(leave, ofDoctor);
        return decide(leave, LeaveStatus.APPROVED, adminNote);
    }

    @Transactional
    public LeaveResponse reject(Long id, String adminNote) {
        return decide(pending(lockRequestsOfSameDoctor(id), id), LeaveStatus.REJECTED, adminNote);
    }

    private List<LeaveRequest> lockRequestsOfSameDoctor(Long id) {
        return leaveLocks.findDoctorId(id).map(leaveLocks::lockByDoctor).orElse(List.of());
    }

    private LeaveRequest pending(List<LeaveRequest> requests, Long id) {
        LeaveRequest leave = requests.stream().filter(l -> l.getId().equals(id)).findFirst()
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Leave request not found"));
        if (leave.getStatus() != LeaveStatus.PENDING) {
            throw conflict("This request was already " + leave.getStatus().name().toLowerCase(Locale.ROOT));
        }
        return leave;
    }

    private LeaveResponse decide(LeaveRequest leave, LeaveStatus status, String adminNote) {
        leave.setStatus(status);
        leave.setAdminNote(adminNote);
        return respond(leave);
    }

    /** Counts days, not requests, and checks each calendar month the leave touches on its own. */
    private void requireWithinMonthlyLimit(LeaveRequest leave, List<LeaveRequest> ofDoctor) {
        YearMonth last = YearMonth.from(leave.getEndDate());
        for (YearMonth month = YearMonth.from(leave.getStartDate()); !month.isAfter(last); month = month.plusMonths(1)) {
            YearMonth current = month;
            long requested = daysIn(leave, current);
            long approved = ofDoctor.stream().filter(l -> l.getStatus() == LeaveStatus.APPROVED)
                    .mapToLong(l -> daysIn(l, current)).sum();
            if (approved + requested > MAX_LEAVE_DAYS_PER_MONTH) {
                throw conflict("The limit is %d leave days per month. %s: %d already approved, %d requested."
                        .formatted(MAX_LEAVE_DAYS_PER_MONTH, current.format(MONTH_NAME), approved, requested));
            }
        }
    }

    private long daysIn(LeaveRequest leave, YearMonth month) {
        LocalDate first = leave.getStartDate().isAfter(month.atDay(1)) ? leave.getStartDate() : month.atDay(1);
        LocalDate last = leave.getEndDate().isBefore(month.atEndOfMonth()) ? leave.getEndDate() : month.atEndOfMonth();
        return Math.max(0, ChronoUnit.DAYS.between(first, last) + 1);
    }

    private LeaveResponse respond(LeaveRequest leave) {
        return LeaveResponse.from(leave, operationsAppointments.countByDoctorIdAndStatusAndDateBetween(
                leave.getDoctor().getId(), AppointmentStatus.BOOKED, leave.getStartDate(), leave.getEndDate()));
    }

    // ---- Appointments ----

    @Transactional(readOnly = true)
    public List<AppointmentResponse> appointments(LocalDate from, LocalDate to) {
        LocalDate start = from != null ? from : LocalDate.now();
        LocalDate end = to != null ? to : LATEST;
        if (start.isAfter(end)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "The start date must not be after the end date");
        }
        return appointments.findByDateBetweenOrderByDateAscStartTimeAsc(start, end).stream()
                .filter(a -> a.getStatus() == AppointmentStatus.BOOKED)
                .map(AppointmentResponse::from).toList();
    }

    @Transactional(readOnly = true)
    public List<LocalTime> freeSlots(Long id, LocalDate date) {
        Appointment appointment = appointments.findById(id).orElseThrow(this::appointmentNotFound);
        requireMovable(appointment);
        return availability.freeSlots(appointment.getDoctor().getId(), date);
    }

    /** Same doctor, new time. The rules for a free time belong to AvailabilityService. */
    @Transactional
    public AppointmentResponse reschedule(Long id, RescheduleRequest request) {
        Appointment appointment = operationsAppointments.lockById(id).orElseThrow(this::appointmentNotFound);
        requireMovable(appointment);
        if (request.date().equals(appointment.getDate()) && request.startTime().equals(appointment.getStartTime())) {
            throw conflict("The appointment is already at this time. Please choose another one.");
        }
        availability.requireAvailable(appointment.getDoctor().getId(), request.date(), request.startTime());
        if (operationsAppointments.existsByPatientIdAndStatusAndDateAndStartTimeAndIdNot(
                appointment.getPatient().getId(), AppointmentStatus.BOOKED,
                request.date(), request.startTime(), id)) {
            throw conflict("The patient already has another appointment at this time");
        }

        appointment.setDate(request.date());
        appointment.setStartTime(request.startTime());
        try {
            appointments.saveAndFlush(appointment);
        } catch (DataIntegrityViolationException e) {
            // Someone booked the slot after the check above; the unique slotKey caught it
            throw conflict("This time was just booked. Please choose another one.");
        }
        return AppointmentResponse.from(appointment);
    }

    private void requireMovable(Appointment appointment) {
        if (appointment.getStatus() != AppointmentStatus.BOOKED) {
            throw conflict("Only booked appointments can be rescheduled");
        }
        if (!appointment.getDoctor().getUser().isActive()) {
            throw conflict("This doctor is inactive. Reactivate the doctor before moving the appointment.");
        }
    }

    private ResponseStatusException appointmentNotFound() {
        return new ResponseStatusException(HttpStatus.NOT_FOUND, "Appointment not found");
    }

    private ResponseStatusException conflict(String message) {
        return new ResponseStatusException(HttpStatus.CONFLICT, message);
    }
}
