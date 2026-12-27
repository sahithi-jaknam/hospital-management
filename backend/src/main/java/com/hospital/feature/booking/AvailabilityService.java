package com.hospital.feature.booking;

import com.hospital.model.*;
import com.hospital.repository.AppointmentRepository;
import com.hospital.repository.DoctorRepository;
import com.hospital.repository.LeaveRequestRepository;
import com.hospital.repository.WorkingHoursRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/**
 * Decides when a doctor can be booked. Feature 6 also calls requireAvailable when
 * rescheduling, so its signature must not change.
 */
@Service
@RequiredArgsConstructor
public class AvailabilityService {

    private static final int SLOT = Appointment.SLOT_MINUTES;

    private final DoctorRepository doctors;
    private final WorkingHoursRepository workingHours;
    private final LeaveRequestRepository leaveRequests;
    private final AppointmentRepository appointments;

    /**
     * Returns normally if the doctor can take an appointment at this time. Otherwise throws
     * a ResponseStatusException: 404 for an unknown or inactive doctor, 400 for a past or
     * misaligned time, 409 when the slot is outside working hours, on approved leave, or
     * already booked.
     */
    public void requireAvailable(Long doctorId, LocalDate date, LocalTime startTime) {
        requireActiveDoctor(doctorId);
        if (!date.atTime(startTime).isAfter(LocalDateTime.now())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Choose a time in the future");
        }
        if (startTime.toNanoOfDay() % LocalTime.of(0, SLOT).toNanoOfDay() != 0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Appointments start on the hour or half hour");
        }
        if (!workingSlots(doctorId, date).contains(startTime)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "The doctor does not work at this time");
        }
        if (isOnLeave(doctorId, date)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "The doctor is on leave on this day");
        }
        if (bookedTimes(doctorId, date).contains(startTime)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "This time is already booked. Please choose another one.");
        }
    }

    /** Start times a patient can still book on this day, in order. */
    public List<LocalTime> freeSlots(Long doctorId, LocalDate date) {
        requireActiveDoctor(doctorId);
        if (isOnLeave(doctorId, date)) {
            return List.of();
        }
        LocalDateTime now = LocalDateTime.now();
        Set<LocalTime> booked = bookedTimes(doctorId, date);
        return workingSlots(doctorId, date).stream()
                .filter(time -> date.atTime(time).isAfter(now) && !booked.contains(time))
                .toList();
    }

    Doctor requireActiveDoctor(Long doctorId) {
        return doctors.findById(doctorId)
                .filter(d -> d.getUser().isActive())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Doctor not found"));
    }

    /** Every slot that starts and ends inside the doctor's hours; empty on a day off. */
    private List<LocalTime> workingSlots(Long doctorId, LocalDate date) {
        Optional<WorkingHours> hours = workingHours.findByDoctorIdAndDayOfWeek(doctorId, date.getDayOfWeek());
        if (hours.isEmpty()) {
            return List.of();
        }
        LocalTime start = hours.get().getStartTime();
        long count = start.until(hours.get().getEndTime(), ChronoUnit.MINUTES) / SLOT;
        return Stream.iterate(start, time -> time.plusMinutes(SLOT)).limit(Math.max(count, 0)).toList();
    }

    private boolean isOnLeave(Long doctorId, LocalDate date) {
        return leaveRequests.findByDoctorIdAndStatus(doctorId, LeaveStatus.APPROVED).stream()
                .anyMatch(leave -> !date.isBefore(leave.getStartDate()) && !date.isAfter(leave.getEndDate()));
    }

    private Set<LocalTime> bookedTimes(Long doctorId, LocalDate date) {
        return appointments.findByDoctorIdAndDateOrderByStartTime(doctorId, date).stream()
                .filter(a -> a.getStatus() != AppointmentStatus.CANCELLED)
                .map(Appointment::getStartTime)
                .collect(Collectors.toSet());
    }
}
