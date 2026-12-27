package com.hospital.feature.booking;

import com.hospital.model.*;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalTime;

public final class BookingDtos {

    private BookingDtos() {
    }

    public record DoctorResponse(Long id, String fullName, String department, String specialization,
                                 String qualification, int experienceYears, BigDecimal consultationFee,
                                 String bio) {

        static DoctorResponse from(Doctor d) {
            return new DoctorResponse(d.getId(), d.getUser().getFullName(), d.getDepartment(),
                    d.getSpecialization(), d.getQualification(), d.getExperienceYears(),
                    d.getConsultationFee(), d.getBio());
        }
    }

    public record TreatmentResponse(Long id, String name, String department, String description,
                                    BigDecimal price) {

        static TreatmentResponse from(Treatment t) {
            return new TreatmentResponse(t.getId(), t.getName(), t.getDepartment(), t.getDescription(),
                    t.getPrice());
        }
    }

    /** treatmentId is null for a plain consultation. */
    public record BookingRequest(
            @NotNull(message = "Choose a doctor") Long doctorId,
            Long treatmentId,
            @NotNull(message = "Choose a date") LocalDate date,
            @NotNull(message = "Choose a time") LocalTime startTime,
            @NotBlank(message = "Tell the doctor why you are visiting")
            @Size(max = 255, message = "Use at most 255 characters") String reason) {
    }

    public record BookingResponse(Long id, String doctorName, String treatmentName, LocalDate date,
                                  LocalTime startTime, AppointmentStatus status, BigDecimal amount) {

        static BookingResponse from(Appointment a, Payment payment) {
            return new BookingResponse(a.getId(), a.getDoctor().getUser().getFullName(),
                    a.getTreatment() == null ? null : a.getTreatment().getName(),
                    a.getDate(), a.getStartTime(), a.getStatus(), payment.getAmount());
        }
    }
}
