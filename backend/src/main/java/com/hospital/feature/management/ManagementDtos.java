package com.hospital.feature.management;

import com.hospital.model.Doctor;
import com.hospital.model.User;
import jakarta.validation.constraints.*;

import java.math.BigDecimal;

public final class ManagementDtos {

    private ManagementDtos() {
    }

    /** Validation group for the login fields, which are only used when a doctor is created. */
    public interface OnCreate {
    }

    /** email and password are ignored when updating: the login belongs to the doctor. */
    public record DoctorRequest(
            @NotBlank(message = "Enter the email", groups = OnCreate.class)
            @Email(message = "Enter a valid email", groups = OnCreate.class)
            @Size(max = 255, message = "Email is too long", groups = OnCreate.class) String email,

            // BCrypt only accepts 72 bytes, so keep to printable ASCII
            @NotNull(message = "Enter a password", groups = OnCreate.class)
            @Size(min = 8, max = 72, message = "Use 8 to 72 characters", groups = OnCreate.class)
            @Pattern(regexp = "[ -~]*", message = "Use only letters, numbers and common symbols",
                    groups = OnCreate.class) String password,

            @NotBlank(message = "Enter the full name")
            @Size(max = 100, message = "Name is too long") String fullName,

            @NotBlank(message = "Enter the phone number")
            @Pattern(regexp = "|\\+?[0-9 ]{7,15}", message = "Enter a valid phone number") String phone,

            @NotBlank(message = "Enter the department")
            @Size(max = 100, message = "Department is too long") String department,

            @NotBlank(message = "Enter the specialization")
            @Size(max = 100, message = "Specialization is too long") String specialization,

            @Size(max = 200, message = "Qualification is too long") String qualification,

            @NotNull(message = "Enter the years of experience")
            @Min(value = 0, message = "Enter 0 to 70 years")
            @Max(value = 70, message = "Enter 0 to 70 years") Integer experienceYears,

            @NotNull(message = "Enter the consultation fee")
            @PositiveOrZero(message = "Fee cannot be negative")
            @Digits(integer = 6, fraction = 2, message = "Enter a valid amount below 10,00,000")
            BigDecimal consultationFee,

            @Size(max = 1000, message = "Use at most 1000 characters") String bio) {
    }

    public record ActiveRequest(@NotNull(message = "Choose active or inactive") Boolean active) {
    }

    /** upcomingAppointments: still BOOKED for today or later, so the admin sees who a deactivation affects. */
    public record DoctorResponse(Long id, String fullName, String email, String phone, String department,
                                 String specialization, String qualification, int experienceYears,
                                 BigDecimal consultationFee, String bio, boolean active,
                                 long upcomingAppointments) {

        static DoctorResponse from(Doctor doctor, long upcomingAppointments) {
            User user = doctor.getUser();
            return new DoctorResponse(doctor.getId(), user.getFullName(), user.getEmail(), user.getPhone(),
                    doctor.getDepartment(), doctor.getSpecialization(), doctor.getQualification(),
                    doctor.getExperienceYears(), doctor.getConsultationFee(), doctor.getBio(),
                    user.isActive(), upcomingAppointments);
        }
    }

    /** doctors counts active doctors; visits and revenue include doctors who have since been deactivated. */
    public record DepartmentSummary(String department, long doctors, long completedVisits, BigDecimal paidRevenue) {
    }

    public record DoctorVisits(Long id, String fullName, String department, boolean active, long completedVisits) {
    }
}
