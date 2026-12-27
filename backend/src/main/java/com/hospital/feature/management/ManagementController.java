package com.hospital.feature.management;

import com.hospital.feature.management.ManagementDtos.*;
import jakarta.validation.Valid;
import jakarta.validation.groups.Default;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;

/** Feature 3: manage doctors, department and visit dashboards. */
@RestController
@RequestMapping("/api/admin")
@RequiredArgsConstructor
public class ManagementController {

    private final ManagementService service;

    @GetMapping("/doctors")
    public List<DoctorResponse> doctors() {
        return service.doctors();
    }

    @PostMapping("/doctors")
    @ResponseStatus(HttpStatus.CREATED)
    public DoctorResponse create(@Validated({OnCreate.class, Default.class}) @RequestBody DoctorRequest request) {
        return service.create(request);
    }

    @PutMapping("/doctors/{id}")
    public DoctorResponse update(@PathVariable Long id, @Valid @RequestBody DoctorRequest request) {
        return service.update(id, request);
    }

    @PutMapping("/doctors/{id}/active")
    public DoctorResponse setActive(@PathVariable Long id, @Valid @RequestBody ActiveRequest request) {
        return service.setActive(id, request.active());
    }

    @GetMapping("/dashboards/departments")
    public List<DepartmentSummary> departments() {
        return service.departments();
    }

    /** Both dates are included, and either can be left out. */
    @GetMapping("/dashboards/doctor-visits")
    public List<DoctorVisits> doctorVisits(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to) {
        return service.doctorVisits(from, to);
    }
}
