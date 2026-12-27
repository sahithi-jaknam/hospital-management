package com.hospital.feature.schedule;

import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** Placeholder for feature 2: working hours and leave requests. Endpoints are listed in PLAN.md. */
@RestController
@RequestMapping("/api/doctor")
@RequiredArgsConstructor
public class ScheduleController {

    private final ScheduleService service;
}
