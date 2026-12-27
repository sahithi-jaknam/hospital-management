package com.hospital.feature.schedule;

import com.hospital.feature.schedule.ScheduleDtos.*;
import com.hospital.model.Appointment;
import com.hospital.model.Doctor;
import com.hospital.model.LeaveRequest;
import com.hospital.model.LeaveStatus;
import com.hospital.model.User;
import com.hospital.model.WorkingHours;
import com.hospital.repository.DoctorRepository;
import com.hospital.repository.LeaveRequestRepository;
import com.hospital.repository.WorkingHoursRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.DayOfWeek;
import java.time.Duration;
import java.time.LocalTime;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class ScheduleService {

    private final DoctorRepository doctors;
    private final WorkingHoursRepository workingHours;
    private final LeaveRequestRepository leaveRequests;

    @Transactional(readOnly = true)
    public List<DayHours> workingHours(User user) {
        return weekOf(doctorOf(user));
    }

    /** Days missing from the given week become days off. */
    @Transactional
    public List<DayHours> replaceWorkingHours(User user, List<DayHours> week) {
        Map<DayOfWeek, DayHours> wanted = validated(week);
        Doctor doctor = doctorOf(user);

        // Existing rows are updated in place: deleting and re-inserting a day breaks its unique constraint
        Map<DayOfWeek, WorkingHours> existing = new EnumMap<>(DayOfWeek.class);
        workingHours.findByDoctorId(doctor.getId()).forEach(row -> existing.put(row.getDayOfWeek(), row));

        existing.forEach((day, row) -> {
            if (!wanted.containsKey(day)) {
                workingHours.delete(row);
            }
        });
        wanted.forEach((day, hours) -> {
            WorkingHours row = existing.getOrDefault(day, new WorkingHours());
            row.setDoctor(doctor);
            row.setDayOfWeek(day);
            row.setStartTime(hours.startTime());
            row.setEndTime(hours.endTime());
            workingHours.save(row);
        });
        return weekOf(doctor);
    }

    @Transactional(readOnly = true)
    public List<LeaveResponse> leaveRequests(User user) {
        return leaveRequests.findByDoctorIdOrderByStartDateDesc(doctorOf(user).getId()).stream()
                .map(LeaveResponse::from).toList();
    }

    /** The monthly limit is not checked here: it applies when an admin approves the request. */
    @Transactional
    public LeaveResponse requestLeave(User user, NewLeaveRequest request) {
        if (request.endDate().isBefore(request.startDate())) {
            throw badRequest("The last day cannot be before the first day");
        }
        Doctor doctor = doctorOf(user);
        boolean overlaps = leaveRequests.findByDoctorIdOrderByStartDateDesc(doctor.getId()).stream()
                .filter(leave -> leave.getStatus() != LeaveStatus.REJECTED)
                .anyMatch(leave -> !leave.getStartDate().isAfter(request.endDate())
                        && !leave.getEndDate().isBefore(request.startDate()));
        if (overlaps) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "You already have a pending or approved leave request on these days");
        }

        LeaveRequest leave = new LeaveRequest();
        leave.setDoctor(doctor);
        leave.setStartDate(request.startDate());
        leave.setEndDate(request.endDate());
        leave.setReason(request.reason().trim());
        return LeaveResponse.from(leaveRequests.save(leave));
    }

    @Transactional
    public void withdrawLeave(User user, Long id) {
        Long doctorId = doctorOf(user).getId();
        LeaveRequest leave = leaveRequests.findById(id)
                .filter(l -> l.getDoctor().getId().equals(doctorId))
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Leave request not found"));
        if (leave.getStatus() != LeaveStatus.PENDING) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Only pending requests can be withdrawn");
        }
        leaveRequests.delete(leave);
    }

    private Doctor doctorOf(User user) {
        return doctors.findByUserId(user.getId()).orElseThrow(
                () -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Doctor profile not found"));
    }

    /** Monday first. */
    private List<DayHours> weekOf(Doctor doctor) {
        return workingHours.findByDoctorId(doctor.getId()).stream()
                .sorted(Comparator.comparing(WorkingHours::getDayOfWeek))
                .map(DayHours::from).toList();
    }

    private Map<DayOfWeek, DayHours> validated(List<DayHours> week) {
        Map<DayOfWeek, DayHours> byDay = new EnumMap<>(DayOfWeek.class);
        for (DayHours hours : week) {
            if (hours == null || hours.dayOfWeek() == null || hours.startTime() == null || hours.endTime() == null) {
                throw badRequest("Each working day needs a day, a start time and an end time");
            }
            if (!onSlotBoundary(hours.startTime()) || !onSlotBoundary(hours.endTime())) {
                throw badRequest("Times must be on the hour or half hour");
            }
            if (!hours.endTime().isAfter(hours.startTime())) {
                throw badRequest("End time must be after start time");
            }
            if (byDay.put(hours.dayOfWeek(), hours) != null) {
                throw badRequest("Each day can be listed only once");
            }
        }
        return byDay;
    }

    private boolean onSlotBoundary(LocalTime time) {
        return time.toNanoOfDay() % Duration.ofMinutes(Appointment.SLOT_MINUTES).toNanos() == 0;
    }

    private ResponseStatusException badRequest(String message) {
        return new ResponseStatusException(HttpStatus.BAD_REQUEST, message);
    }
}
