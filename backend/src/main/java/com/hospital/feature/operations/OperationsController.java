package com.hospital.feature.operations;

import com.hospital.feature.operations.OperationsDtos.*;
import com.hospital.model.LeaveStatus;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

/** Feature 6: leave approval and rescheduling. */
@RestController
@RequestMapping("/api/admin")
@RequiredArgsConstructor
public class OperationsController {

    private final OperationsService service;

    /** Without a status, requests of every status are returned. */
    @GetMapping("/leave-requests")
    public List<LeaveResponse> leaveRequests(@RequestParam(required = false) LeaveStatus status) {
        return service.leaveRequests(status);
    }

    @PostMapping("/leave-requests/{id}/approve")
    public LeaveResponse approve(@PathVariable Long id,
                                 @Valid @RequestBody(required = false) DecisionRequest request) {
        return service.approve(id, noteOf(request));
    }

    @PostMapping("/leave-requests/{id}/reject")
    public LeaveResponse reject(@PathVariable Long id,
                                @Valid @RequestBody(required = false) DecisionRequest request) {
        return service.reject(id, noteOf(request));
    }

    /** BOOKED appointments only. Both dates are included; from defaults to today and to is open. */
    @GetMapping("/appointments")
    public List<AppointmentResponse> appointments(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to) {
        return service.appointments(from, to);
    }

    /** Free start times with the same doctor, to choose a new time from. */
    @GetMapping("/appointments/{id}/slots")
    public List<LocalTime> slots(
            @PathVariable Long id,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date) {
        return service.freeSlots(id, date);
    }

    @PutMapping("/appointments/{id}/reschedule")
    public AppointmentResponse reschedule(@PathVariable Long id, @Valid @RequestBody RescheduleRequest request) {
        return service.reschedule(id, request);
    }

    private String noteOf(DecisionRequest request) {
        return request == null || request.adminNote() == null || request.adminNote().isBlank()
                ? null : request.adminNote().trim();
    }
}
