package com.hospital.feature.records;

import com.hospital.feature.records.RecordsDtos.PaymentResponse;
import com.hospital.feature.records.RecordsDtos.PrescriptionResponse;
import com.hospital.model.AppointmentStatus;
import com.hospital.model.Payment;
import com.hospital.model.PaymentMethod;
import com.hospital.repository.PaymentRepository;
import com.hospital.repository.PrescriptionRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Locale;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class RecordsService {

    private final PrescriptionRepository prescriptions;
    private final PaymentRepository payments;
    private final RecordsPaymentRepository recordsPayments;

    public List<PrescriptionResponse> findPrescriptions(Long patientId) {
        return prescriptions.findByAppointmentPatientIdOrderByCreatedAtDesc(patientId).stream()
                .map(PrescriptionResponse::from)
                .toList();
    }

    public List<PaymentResponse> findPayments(Long patientId) {
        return payments.findByAppointmentPatientIdOrderByAppointmentDateDesc(patientId).stream()
                .map(PaymentResponse::from)
                .toList();
    }

    /** Mock payment: no money moves and no card details are involved. */
    @Transactional
    public PaymentResponse pay(Long patientId, Long paymentId, PaymentMethod method) {
        Payment payment = findOwn(patientId, paymentId);
        if (payment.getAppointment().getStatus() == AppointmentStatus.CANCELLED) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "This appointment was cancelled, so there is nothing to pay");
        }
        String transactionRef = "MOCK-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase(Locale.ROOT);
        if (recordsPayments.markPaid(paymentId, method, transactionRef, LocalDateTime.now()) == 0) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "This payment has already been made");
        }
        return PaymentResponse.from(findOwn(patientId, paymentId));
    }

    private Payment findOwn(Long patientId, Long paymentId) {
        return recordsPayments.findByIdAndAppointmentPatientId(paymentId, patientId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Payment not found"));
    }
}
