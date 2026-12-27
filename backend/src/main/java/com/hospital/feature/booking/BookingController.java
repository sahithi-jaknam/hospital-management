package com.hospital.feature.booking;

import com.hospital.feature.booking.BookingDtos.*;
import com.hospital.model.User;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

/** Feature 1: browse doctors and treatments, book appointments. */
@RestController
@RequestMapping("/api/patient")
@RequiredArgsConstructor
public class BookingController {

    private final BookingService service;
    private final AvailabilityService availability;

    @GetMapping("/doctors")
    public List<DoctorResponse> doctors(@RequestParam(defaultValue = "") String search,
                                        @RequestParam(defaultValue = "") String department) {
        return service.findDoctors(search, department);
    }

    @GetMapping("/treatments")
    public List<TreatmentResponse> treatments(@RequestParam(defaultValue = "") String search,
                                              @RequestParam(defaultValue = "") String department) {
        return service.findTreatments(search, department);
    }

    @GetMapping("/doctors/{id}/slots")
    public List<LocalTime> slots(@PathVariable Long id, @RequestParam LocalDate date) {
        return availability.freeSlots(id, date);
    }

    @PostMapping("/appointments")
    @ResponseStatus(HttpStatus.CREATED)
    public BookingResponse book(@AuthenticationPrincipal User patient,
                                @Valid @RequestBody BookingRequest request) {
        return service.book(patient, request);
    }
}
