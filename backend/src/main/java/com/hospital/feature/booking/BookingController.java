package com.hospital.feature.booking;

import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** Placeholder for feature 1: browse doctors and treatments, book appointments. Endpoints are listed in PLAN.md. */
@RestController
@RequestMapping("/api/patient")
@RequiredArgsConstructor
public class BookingController {

    private final BookingService service;
}
