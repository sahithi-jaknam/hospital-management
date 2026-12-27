package com.hospital.feature.records;

import com.hospital.model.*;
import com.hospital.repository.PaymentRepository;
import com.hospital.repository.PrescriptionRepository;
import com.hospital.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.AuthorityUtils;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.RequestPostProcessor;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.authentication;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/** Runs against the sample data; every test is rolled back. */
@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class RecordsApiTests {

    private static final String ASHA = "patient@hospital.com";
    private static final String ROHAN = "rohan.gupta@example.com";

    @Autowired
    MockMvc mvc;
    @Autowired
    UserRepository users;
    @Autowired
    PrescriptionRepository prescriptions;
    @Autowired
    PaymentRepository payments;

    private User user(String email) {
        return users.findByEmail(email).orElseThrow();
    }

    private RequestPostProcessor as(String email) {
        User user = user(email);
        return authentication(new UsernamePasswordAuthenticationToken(
                user, null, AuthorityUtils.createAuthorityList("ROLE_" + user.getRole())));
    }

    private Payment pendingPayment(String email) {
        return payments.findByAppointmentPatientIdOrderByAppointmentDateDesc(user(email).getId()).stream()
                .filter(p -> p.getStatus() == PaymentStatus.PENDING).findFirst().orElseThrow();
    }

    private ResultActions pay(String email, Long id, String body) throws Exception {
        return mvc.perform(post("/api/patient/payments/{id}/pay", id).with(as(email))
                .contentType(MediaType.APPLICATION_JSON).content(body));
    }

    @Test
    void listsOnlyOwnPrescriptionsNewestFirst() throws Exception {
        List<Prescription> own = prescriptions
                .findByAppointmentPatientIdOrderByCreatedAtDesc(user(ASHA).getId());
        List<Integer> ids = own.stream().map(p -> p.getId().intValue()).toList();
        List<LocalDate> dates = own.stream().map(p -> p.getAppointment().getDate()).toList();
        assertThat(own).hasSizeGreaterThan(1).hasSizeLessThan((int) prescriptions.count());
        assertThat(dates).isSortedAccordingTo((a, b) -> b.compareTo(a));

        mvc.perform(get("/api/patient/prescriptions").with(as(ASHA)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[*].id", is(ids)))
                .andExpect(jsonPath("$[0].visitDate").value(dates.get(0).toString()))
                .andExpect(jsonPath("$[0].doctorName").isNotEmpty())
                .andExpect(jsonPath("$[0].diagnosis").isNotEmpty())
                .andExpect(jsonPath("$[0].medicines").isNotEmpty());
    }

    @Test
    void listsOnlyOwnPayments() throws Exception {
        List<Integer> ids = payments.findByAppointmentPatientIdOrderByAppointmentDateDesc(user(ASHA).getId())
                .stream().map(p -> p.getId().intValue()).toList();
        assertThat(ids).isNotEmpty().hasSizeLessThan((int) payments.count());

        mvc.perform(get("/api/patient/payments").with(as(ASHA)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[*].id", is(ids)))
                .andExpect(jsonPath("$[*].status", hasItems("PENDING", "PAID")));
    }

    @Test
    void payingMarksThePaymentPaidWithAMockReference() throws Exception {
        Long id = pendingPayment(ASHA).getId();
        pay(ASHA, id, "{\"method\":\"UPI\"}")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("PAID"))
                .andExpect(jsonPath("$.method").value("UPI"))
                .andExpect(jsonPath("$.transactionRef", startsWith("MOCK-")))
                .andExpect(jsonPath("$.paidAt").isNotEmpty());
        assertThat(payments.findById(id).orElseThrow().getStatus()).isEqualTo(PaymentStatus.PAID);
    }

    @Test
    void payingTwiceIsRefusedAndKeepsTheFirstReference() throws Exception {
        Long id = pendingPayment(ASHA).getId();
        pay(ASHA, id, "{\"method\":\"CARD\"}").andExpect(status().isOk());
        String firstRef = payments.findById(id).orElseThrow().getTransactionRef();

        pay(ASHA, id, "{\"method\":\"UPI\"}")
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message", containsString("already")));
        Payment saved = payments.findById(id).orElseThrow();
        assertThat(saved.getTransactionRef()).isEqualTo(firstRef);
        assertThat(saved.getMethod()).isEqualTo(PaymentMethod.CARD);
    }

    @Test
    void cancelledAppointmentCannotBePaid() throws Exception {
        Payment payment = pendingPayment(ASHA);
        payment.getAppointment().setStatus(AppointmentStatus.CANCELLED);

        pay(ASHA, payment.getId(), "{\"method\":\"CARD\"}")
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message", containsString("cancelled")));
        assertThat(payment.getStatus()).isEqualTo(PaymentStatus.PENDING);
    }

    @Test
    void anotherPatientsPaymentLooksMissing() throws Exception {
        Payment payment = pendingPayment(ROHAN);
        pay(ASHA, payment.getId(), "{\"method\":\"CARD\"}").andExpect(status().isNotFound());
        assertThat(payment.getStatus()).isEqualTo(PaymentStatus.PENDING);
    }

    @Test
    void methodMustBeGivenAndValid() throws Exception {
        Long id = pendingPayment(ASHA).getId();
        pay(ASHA, id, "{}").andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.method").exists());
        pay(ASHA, id, "{\"method\":\"GOLD\"}").andExpect(status().isBadRequest());
    }

    @Test
    void otherRolesAreRefused() throws Exception {
        for (String email : List.of("doctor@hospital.com", "admin@hospital.com")) {
            mvc.perform(get("/api/patient/prescriptions").with(as(email))).andExpect(status().isForbidden());
            mvc.perform(get("/api/patient/payments").with(as(email))).andExpect(status().isForbidden());
        }
    }
}
