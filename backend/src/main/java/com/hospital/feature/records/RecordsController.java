package com.hospital.feature.records;

import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** Placeholder for feature 4: past prescriptions and mock payments. Endpoints are listed in PLAN.md. */
@RestController
@RequestMapping("/api/patient")
@RequiredArgsConstructor
public class RecordsController {

    private final RecordsService service;
}
