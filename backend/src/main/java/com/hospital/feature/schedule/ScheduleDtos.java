package com.hospital.feature.schedule;

import com.hospital.model.LeaveRequest;
import com.hospital.model.LeaveStatus;
import com.hospital.model.WorkingHours;
import jakarta.validation.constraints.FutureOrPresent;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalTime;

public final class ScheduleDtos {

    private ScheduleDtos() {
    }

    /** One working day, used for both the request and the response. */
    public record DayHours(DayOfWeek dayOfWeek, LocalTime startTime, LocalTime endTime) {

        static DayHours from(WorkingHours hours) {
            return new DayHours(hours.getDayOfWeek(), hours.getStartTime(), hours.getEndTime());
        }
    }

    public record NewLeaveRequest(
            @NotNull(message = "Choose the first day")
            @FutureOrPresent(message = "Leave must start today or later") LocalDate startDate,

            @NotNull(message = "Choose the last day") LocalDate endDate,

            @NotBlank(message = "Enter a reason")
            @Size(max = 255, message = "Use at most 255 characters") String reason) {
    }

    public record LeaveResponse(Long id, LocalDate startDate, LocalDate endDate, String reason,
                                LeaveStatus status, String adminNote) {

        static LeaveResponse from(LeaveRequest leave) {
            return new LeaveResponse(leave.getId(), leave.getStartDate(), leave.getEndDate(),
                    leave.getReason(), leave.getStatus(), leave.getAdminNote());
        }
    }
}
