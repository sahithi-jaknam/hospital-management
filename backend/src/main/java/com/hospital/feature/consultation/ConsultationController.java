package com.hospital.feature.consultation;

import com.hospital.feature.consultation.ConsultationDtos.*;
import com.hospital.model.User;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/** The logged-in doctor's appointments, patient history and prescriptions. */
@RestController
@RequestMapping("/api/doctor")
@RequiredArgsConstructor
public class ConsultationController {

    private final ConsultationService service;

    @GetMapping("/appointments/today")
    public List<AppointmentResponse> today(@AuthenticationPrincipal User user) {
        return service.today(user);
    }

    @GetMapping("/appointments/past")
    public List<AppointmentResponse> past(@AuthenticationPrincipal User user) {
        return service.past(user);
    }

    @GetMapping("/patients/{patientId}/history")
    public PatientHistory history(@AuthenticationPrincipal User user, @PathVariable Long patientId) {
        return service.history(user, patientId);
    }

    @PostMapping("/appointments/{id}/prescription")
    @ResponseStatus(HttpStatus.CREATED)
    public Visit prescribe(@AuthenticationPrincipal User user, @PathVariable Long id,
                           @Valid @RequestBody NewPrescription request) {
        return service.prescribe(user, id, request);
    }
}
