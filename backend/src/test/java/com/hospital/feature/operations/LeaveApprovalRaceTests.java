package com.hospital.feature.operations;

import com.hospital.model.Doctor;
import com.hospital.model.LeaveRequest;
import com.hospital.model.LeaveStatus;
import com.hospital.repository.DoctorRepository;
import com.hospital.repository.LeaveRequestRepository;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDate;
import java.time.YearMonth;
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
class LeaveApprovalRaceTests {

    @Autowired
    OperationsService service;
    @Autowired
    DoctorRepository doctors;
    @Autowired
    LeaveRequestRepository leaveRequests;

    private final List<Long> created = new ArrayList<>();

    @AfterEach
    void removeRequests() {
        leaveRequests.deleteAllById(created);
    }

    @Test
    void approvalsAtTheSameMomentCannotPassTheMonthlyLimit() throws Exception {
        Doctor doctor = doctors.findAll().get(0);
        LocalDate day = YearMonth.now().plusMonths(8).atDay(5);
        for (int i = 0; i < 5; i++) {
            LeaveRequest leave = new LeaveRequest();
            leave.setDoctor(doctor);
            leave.setStartDate(day.plusDays(i));
            leave.setEndDate(day.plusDays(i));
            leave.setReason("Race");
            created.add(leaveRequests.save(leave).getId());
        }

        CountDownLatch start = new CountDownLatch(1);
        ExecutorService pool = Executors.newFixedThreadPool(created.size());
        List<Future<HttpStatus>> results = new ArrayList<>();
        for (Long id : created) {
            results.add(pool.submit(() -> {
                start.await();
                try {
                    service.approve(id, null);
                    return HttpStatus.OK;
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
        assertThat(statuses).containsExactlyInAnyOrder(
                HttpStatus.OK, HttpStatus.OK, HttpStatus.CONFLICT, HttpStatus.CONFLICT, HttpStatus.CONFLICT);
        assertThat(leaveRequests.findAllById(created))
                .filteredOn(l -> l.getStatus() == LeaveStatus.APPROVED).hasSize(2);
    }
}
