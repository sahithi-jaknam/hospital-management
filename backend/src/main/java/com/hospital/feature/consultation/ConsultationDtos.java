package com.hospital.feature.consultation;

import com.hospital.model.Appointment;
import com.hospital.model.AppointmentStatus;
import com.hospital.model.Prescription;
import com.hospital.model.Treatment;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

public final class ConsultationDtos {

    private ConsultationDtos() {
    }

    /** treatment is null for a plain consultation. */
    public record AppointmentResponse(Long id, Long patientId, String patientName, LocalDate date,
                                      LocalTime startTime, String treatment, String reason,
                                      AppointmentStatus status) {

        static AppointmentResponse from(Appointment a) {
            return new AppointmentResponse(a.getId(), a.getPatient().getId(), a.getPatient().getFullName(),
                    a.getDate(), a.getStartTime(), nameOf(a.getTreatment()), a.getReason(), a.getStatus());
        }
    }

    public record PatientHistory(Long patientId, String patientName, LocalDate dateOfBirth, List<Visit> visits) {
    }

    /** One completed visit; id is the appointment's. The last three are null if nothing was prescribed. */
    public record Visit(Long id, LocalDate date, LocalTime startTime, String doctorName, String department,
                        String treatment, String reason, String diagnosis, String medicines, String notes) {

        static Visit from(Appointment a, Prescription p) {
            return new Visit(a.getId(), a.getDate(), a.getStartTime(), a.getDoctor().getUser().getFullName(),
                    a.getDoctor().getDepartment(), nameOf(a.getTreatment()), a.getReason(),
                    p == null ? null : p.getDiagnosis(),
                    p == null ? null : p.getMedicines(),
                    p == null ? null : p.getNotes());
        }
    }

    /** The sizes match the columns of {@link Prescription}. */
    public record NewPrescription(
            @NotBlank(message = "Enter a diagnosis")
            @Size(max = 255, message = "Use at most 255 characters") String diagnosis,

            @NotBlank(message = "Enter at least one medicine")
            @Size(max = 2000, message = "Use at most 2000 characters") String medicines,

            @Size(max = 2000, message = "Use at most 2000 characters") String notes) {
    }

    private static String nameOf(Treatment treatment) {
        return treatment == null ? null : treatment.getName();
    }
}
