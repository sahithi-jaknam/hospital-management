package com.hospital.feature.booking;

import com.hospital.feature.booking.BookingDtos.BookingRequest;
import com.hospital.model.*;
import com.hospital.repository.*;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.temporal.TemporalAdjusters;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

import static org.assertj.core.api.Assertions.assertThat;

/** Real parallel transactions, so nothing is rolled back: created rows are removed afterwards. */
@SpringBootTest
@AutoConfigureMockMvc
class BookingRaceTests {

    private static final LocalDate MONDAY =
            LocalDate.now().plusWeeks(6).with(TemporalAdjusters.nextOrSame(DayOfWeek.MONDAY));

    @Autowired
    BookingService service;
    @Autowired
    UserRepository users;
    @Autowired
    DoctorRepository doctors;
    @Autowired
    AppointmentRepository appointments;
    @Autowired
    PaymentRepository payments;

    @AfterEach
    void removeBookings() {
        appointments.findByDateBetweenOrderByDateAscStartTimeAsc(MONDAY, MONDAY).forEach(a -> {
            payments.findByAppointmentId(a.getId()).ifPresent(payments::delete);
            appointments.delete(a);
        });
    }

    @Test
    void onlyOneOfManyPatientsGetsTheSlot() throws Exception {
        List<User> patients = users.findAll().stream().filter(u -> u.getRole() == Role.PATIENT).toList();
        Long doctorId = doctors.findAll().get(0).getId();
        BookingRequest request = new BookingRequest(doctorId, null, MONDAY, LocalTime.of(11, 0), "Check-up");

        CountDownLatch start = new CountDownLatch(1);
        ExecutorService pool = Executors.newFixedThreadPool(patients.size());
        List<Future<HttpStatus>> results = new ArrayList<>();
        for (User patient : patients) {
            results.add(pool.submit(() -> {
                start.await();
                try {
                    service.book(patient, request);
                    return HttpStatus.CREATED;
                } catch (ResponseStatusException e) {
                    return HttpStatus.valueOf(e.getStatusCode().value());
                }
            }));
        }
        start.countDown();

        List<HttpStatus> statuses = new ArrayList<>();
        for (Future<HttpStatus> result : results) {
            statuses.add(result.get());
        }
        pool.shutdown();
        assertThat(statuses).hasSizeGreaterThan(1).containsOnlyOnce(HttpStatus.CREATED)
                .containsOnly(HttpStatus.CREATED, HttpStatus.CONFLICT);
        assertThat(appointments.findByDoctorIdAndDateOrderByStartTime(doctorId, MONDAY)).hasSize(1);
    }
}
