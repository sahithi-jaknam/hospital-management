package com.hospital.feature.booking;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDate;
import java.time.LocalTime;

/**
 * Placeholder, implemented by feature 1. Feature 6 also calls it when rescheduling,
 * so the method signature must not change.
 */
@Service
public class AvailabilityService {

    /**
     * Returns normally if the doctor can take an appointment at this time. Otherwise throws
     * a ResponseStatusException: 400 for a past or misaligned time, 409 when the slot is outside
     * working hours, on approved leave, or already booked.
     */
    public void requireAvailable(Long doctorId, LocalDate date, LocalTime startTime) {
        throw new ResponseStatusException(HttpStatus.NOT_IMPLEMENTED, "Availability check is not built yet");
    }
}
