package com.hospital.feature.operations;

import com.hospital.model.Appointment;
import com.hospital.model.LeaveRequest;
import com.hospital.model.LeaveStatus;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;
import java.time.LocalTime;

public final class OperationsDtos {

    private OperationsDtos() {
    }

    public record DecisionRequest(
            @Size(max = 255, message = "Use at most 255 characters") String adminNote) {
    }

    public record RescheduleRequest(
            @NotNull(message = "Choose a date") LocalDate date,
            @NotNull(message = "Choose a time") LocalTime startTime) {
    }

    /** bookedAppointments: visits still BOOKED on the leave days, which need to be moved. */
    public record LeaveResponse(Long id, String doctorName, String department, LocalDate startDate,
                                LocalDate endDate, String reason, LeaveStatus status, String adminNote,
                                long bookedAppointments) {

        static LeaveResponse from(LeaveRequest leave, long bookedAppointments) {
            return new LeaveResponse(leave.getId(), leave.getDoctor().getUser().getFullName(),
                    leave.getDoctor().getDepartment(), leave.getStartDate(), leave.getEndDate(),
                    leave.getReason(), leave.getStatus(), leave.getAdminNote(), bookedAppointments);
        }
    }

    /** treatmentName is null for a plain consultation. */
    public record AppointmentResponse(Long id, String patientName, String doctorName, String department,
                                      String treatmentName, String reason, LocalDate date, LocalTime startTime) {

        static AppointmentResponse from(Appointment a) {
            return new AppointmentResponse(a.getId(), a.getPatient().getFullName(),
                    a.getDoctor().getUser().getFullName(), a.getDoctor().getDepartment(),
                    a.getTreatment() != null ? a.getTreatment().getName() : null,
                    a.getReason(), a.getDate(), a.getStartTime());
        }
    }
}
