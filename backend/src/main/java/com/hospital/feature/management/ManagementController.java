package com.hospital.feature.management;

import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** Placeholder for feature 3: manage doctors, department and visit dashboards. Endpoints are listed in PLAN.md. */
@RestController
@RequestMapping("/api/admin")
@RequiredArgsConstructor
public class ManagementController {

    private final ManagementService service;
}
