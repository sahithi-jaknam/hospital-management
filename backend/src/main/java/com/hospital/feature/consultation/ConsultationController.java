package com.hospital.feature.consultation;

import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** Placeholder for feature 5: appointments, patient history, write prescription. Endpoints are listed in PLAN.md. */
@RestController
@RequestMapping("/api/doctor")
@RequiredArgsConstructor
public class ConsultationController {

    private final ConsultationService service;
}
