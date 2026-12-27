package com.hospital.feature.records;

import com.hospital.model.*;
import com.hospital.repository.PaymentRepository;
import com.hospital.repository.UserRepository;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

import static org.assertj.core.api.Assertions.assertThat;

/** Real parallel transactions, so nothing is rolled back: the payment is reset afterwards. */
@SpringBootTest
@AutoConfigureMockMvc
class PaymentRaceTests {

    private static final int CLICKS = 5;

    @Autowired
    RecordsService service;
    @Autowired
    UserRepository users;
    @Autowired
    PaymentRepository payments;

    private Long patientId;
    private Long paymentId;

    @BeforeEach
    void findPendingPayment() {
        patientId = users.findByEmail("patient@hospital.com").orElseThrow().getId();
        paymentId = payments.findByAppointmentPatientIdOrderByAppointmentDateDesc(patientId).stream()
                .filter(p -> p.getStatus() == PaymentStatus.PENDING).findFirst().orElseThrow().getId();
    }

    @AfterEach
    void resetPayment() {
        Payment payment = payments.findById(paymentId).orElseThrow();
        payment.setStatus(PaymentStatus.PENDING);
        payment.setMethod(null);
        payment.setTransactionRef(null);
        payment.setPaidAt(null);
        payments.save(payment);
    }

    @Test
    void manyClicksAtOncePayOnlyOnce() throws Exception {
        CountDownLatch start = new CountDownLatch(1);
        ExecutorService pool = Executors.newFixedThreadPool(CLICKS);
        List<Future<HttpStatus>> results = new ArrayList<>();
        for (int i = 0; i < CLICKS; i++) {
            results.add(pool.submit(() -> {
                start.await();
                try {
                    service.pay(patientId, paymentId, PaymentMethod.CARD);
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
        assertThat(statuses).containsOnlyOnce(HttpStatus.OK).containsOnly(HttpStatus.OK, HttpStatus.CONFLICT);
    }
}
