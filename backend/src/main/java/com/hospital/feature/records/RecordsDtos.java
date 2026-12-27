package com.hospital.feature.records;

import com.hospital.model.*;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

public final class RecordsDtos {

    private RecordsDtos() {
    }

    /** medicines has one medicine per line. treatmentName is null for a plain consultation. */
    public record PrescriptionResponse(Long id, LocalDate visitDate, String doctorName, String department,
                                       String treatmentName, String diagnosis, String medicines, String notes) {

        static PrescriptionResponse from(Prescription p) {
            Appointment visit = p.getAppointment();
            return new PrescriptionResponse(p.getId(), visit.getDate(), visit.getDoctor().getUser().getFullName(),
                    visit.getDoctor().getDepartment(), nameOfTreatment(visit),
                    p.getDiagnosis(), p.getMedicines(), p.getNotes());
        }
    }

    /** method, transactionRef and paidAt are null until the payment is made. */
    public record PaymentResponse(Long id, LocalDate visitDate, String doctorName, String treatmentName,
                                  AppointmentStatus appointmentStatus, BigDecimal amount, PaymentStatus status,
                                  PaymentMethod method, String transactionRef, LocalDateTime paidAt) {

        static PaymentResponse from(Payment p) {
            Appointment visit = p.getAppointment();
            return new PaymentResponse(p.getId(), visit.getDate(), visit.getDoctor().getUser().getFullName(),
                    nameOfTreatment(visit), visit.getStatus(), p.getAmount(), p.getStatus(),
                    p.getMethod(), p.getTransactionRef(), p.getPaidAt());
        }
    }

    public record PayRequest(@NotNull(message = "Choose how to pay") PaymentMethod method) {
    }

    private static String nameOfTreatment(Appointment visit) {
        return visit.getTreatment() == null ? null : visit.getTreatment().getName();
    }
}
