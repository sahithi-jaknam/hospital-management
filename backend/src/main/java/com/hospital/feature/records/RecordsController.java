package com.hospital.feature.records;

import com.hospital.feature.records.RecordsDtos.PayRequest;
import com.hospital.feature.records.RecordsDtos.PaymentResponse;
import com.hospital.feature.records.RecordsDtos.PrescriptionResponse;
import com.hospital.model.User;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/** Feature 4: a patient's past prescriptions and mock payments. */
@RestController
@RequestMapping("/api/patient")
@RequiredArgsConstructor
public class RecordsController {

    private final RecordsService service;

    @GetMapping("/prescriptions")
    public List<PrescriptionResponse> prescriptions(@AuthenticationPrincipal User patient) {
        return service.findPrescriptions(patient.getId());
    }

    @GetMapping("/payments")
    public List<PaymentResponse> payments(@AuthenticationPrincipal User patient) {
        return service.findPayments(patient.getId());
    }

    @PostMapping("/payments/{id}/pay")
    public PaymentResponse pay(@AuthenticationPrincipal User patient, @PathVariable Long id,
                               @Valid @RequestBody PayRequest request) {
        return service.pay(patient.getId(), id, request.method());
    }
}
