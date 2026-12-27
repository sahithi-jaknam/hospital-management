package com.hospital.feature.schedule;

import com.hospital.feature.schedule.ScheduleDtos.*;
import com.hospital.model.User;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/** The logged-in doctor's working hours and leave requests. */
@RestController
@RequestMapping("/api/doctor")
@RequiredArgsConstructor
public class ScheduleController {

    private final ScheduleService service;

    @GetMapping("/working-hours")
    public List<DayHours> workingHours(@AuthenticationPrincipal User user) {
        return service.workingHours(user);
    }

    @PutMapping("/working-hours")
    public List<DayHours> replaceWorkingHours(@AuthenticationPrincipal User user,
                                              @RequestBody List<DayHours> week) {
        return service.replaceWorkingHours(user, week);
    }

    @GetMapping("/leave-requests")
    public List<LeaveResponse> leaveRequests(@AuthenticationPrincipal User user) {
        return service.leaveRequests(user);
    }

    @PostMapping("/leave-requests")
    @ResponseStatus(HttpStatus.CREATED)
    public LeaveResponse requestLeave(@AuthenticationPrincipal User user,
                                      @Valid @RequestBody NewLeaveRequest request) {
        return service.requestLeave(user, request);
    }

    @DeleteMapping("/leave-requests/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void withdrawLeave(@AuthenticationPrincipal User user, @PathVariable Long id) {
        service.withdrawLeave(user, id);
    }
}
