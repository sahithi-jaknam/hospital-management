package com.hospital.feature.operations;

import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** Placeholder for feature 6: leave approval and rescheduling. Endpoints are listed in PLAN.md. */
@RestController
@RequestMapping("/api/admin")
@RequiredArgsConstructor
public class OperationsController {

    private final OperationsService service;
}
