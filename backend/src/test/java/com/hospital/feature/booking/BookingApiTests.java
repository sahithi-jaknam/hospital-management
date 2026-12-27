package com.hospital.feature.booking;

import com.hospital.model.*;
import com.hospital.repository.*;
import org.junit.jupiter.api.BeforeEach;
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

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.temporal.TemporalAdjusters;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.authentication;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/** Runs against the sample data. Dr. Priya Iyer (Dermatology) works Monday to Friday, 10:00 to 18:00. */
@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class BookingApiTests {

    /** Far enough ahead that the sample data has nothing on this day. */
    private static final LocalDate MONDAY =
            LocalDate.now().plusWeeks(5).with(TemporalAdjusters.nextOrSame(DayOfWeek.MONDAY));

    @Autowired
    MockMvc mvc;
    @Autowired
    UserRepository users;
    @Autowired
    DoctorRepository doctors;
    @Autowired
    TreatmentRepository treatments;
    @Autowired
    AppointmentRepository appointments;
    @Autowired
    PaymentRepository payments;

    private Doctor priya;
    private Doctor arjun;

    @BeforeEach
    void setUp() {
        priya = doctor("priya.iyer@hospital.com");
        arjun = doctor("doctor@hospital.com");
    }

    private Doctor doctor(String email) {
        return doctors.findByUserId(users.findByEmail(email).orElseThrow().getId()).orElseThrow();
    }

    private RequestPostProcessor as(String email) {
        User user = users.findByEmail(email).orElseThrow();
        return authentication(new UsernamePasswordAuthenticationToken(
                user, null, AuthorityUtils.createAuthorityList("ROLE_" + user.getRole())));
    }

    private ResultActions book(String email, Doctor doctor, Long treatmentId, String time) throws Exception {
        return mvc.perform(post("/api/patient/appointments").with(as(email))
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {"doctorId":%d,"treatmentId":%s,"date":"%s","startTime":"%s","reason":"Itchy skin"}"""
                        .formatted(doctor.getId(), treatmentId, MONDAY, time)));
    }

    private Treatment treatment(String department) {
        return treatments.findAll().stream()
                .filter(t -> t.getDepartment().equals(department)).findFirst().orElseThrow();
    }

    @Test
    void searchesDoctorsByNameSpecializationAndDepartment() throws Exception {
        RequestPostProcessor patient = as("patient@hospital.com");
        mvc.perform(get("/api/patient/doctors?search=PRIYA").with(patient))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].fullName").value("Dr. Priya Iyer"));
        mvc.perform(get("/api/patient/doctors?search=heart failure&department=Cardiology").with(patient))
                .andExpect(jsonPath("$[*].fullName", contains("Dr. Lakshmi Rao")));
        mvc.perform(get("/api/patient/doctors?search=priya&department=Cardiology").with(patient))
                .andExpect(jsonPath("$", empty()));
    }

    @Test
    void hidesInactiveDoctors() throws Exception {
        priya.getUser().setActive(false);
        mvc.perform(get("/api/patient/doctors").with(as("patient@hospital.com")))
                .andExpect(jsonPath("$", not(empty())))
                .andExpect(jsonPath("$[*].fullName", not(hasItem("Dr. Priya Iyer"))));
        book("patient@hospital.com", priya, null, "10:00").andExpect(status().isNotFound());
    }

    @Test
    void searchesTreatments() throws Exception {
        mvc.perform(get("/api/patient/treatments?search=allergy&department=Dermatology")
                        .with(as("patient@hospital.com")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[*].name", contains("Skin Allergy Test")));
    }

    @Test
    void bookingTakesTheSlotAndCreatesPendingPayment() throws Exception {
        book("patient@hospital.com", priya, null, "10:30")
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("BOOKED"))
                .andExpect(jsonPath("$.amount").value(700));

        Appointment saved = appointments.findByDoctorIdAndDateOrderByStartTime(priya.getId(), MONDAY).get(0);
        assertThat(saved.getPatient().getEmail()).isEqualTo("patient@hospital.com");
        Payment payment = payments.findByAppointmentId(saved.getId()).orElseThrow();
        assertThat(payment.getStatus()).isEqualTo(PaymentStatus.PENDING);

        mvc.perform(get("/api/patient/doctors/{id}/slots", priya.getId()).param("date", MONDAY.toString())
                        .with(as("rohan.gupta@example.com")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(15)))
                .andExpect(jsonPath("$", hasItem("10:00:00")))
                .andExpect(jsonPath("$", not(hasItem("10:30:00"))));
    }

    @Test
    void secondBookingOfTheSameSlotIsRefused() throws Exception {
        book("patient@hospital.com", priya, null, "11:00").andExpect(status().isCreated());
        book("rohan.gupta@example.com", priya, null, "11:00")
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message", containsString("already booked")));
        assertThat(appointments.findByDoctorIdAndDateOrderByStartTime(priya.getId(), MONDAY)).hasSize(1);
    }

    @Test
    void patientCannotBeInTwoPlacesAtOnce() throws Exception {
        book("patient@hospital.com", priya, null, "11:00").andExpect(status().isCreated());
        book("patient@hospital.com", arjun, null, "11:00")
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message", containsString("another appointment")));
    }

    @Test
    void treatmentSetsThePriceAndMustMatchTheDepartment() throws Exception {
        Treatment treatment = treatment("Dermatology");
        book("patient@hospital.com", priya, treatment.getId(), "12:00")
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.treatmentName").value(treatment.getName()))
                .andExpect(jsonPath("$.amount").value(treatment.getPrice().intValue()));
        book("patient@hospital.com", priya, treatment("Cardiology").getId(), "13:00")
                .andExpect(status().isBadRequest());
    }

    @Test
    void missingFieldsAreReportedAndOtherRolesAreRefused() throws Exception {
        mvc.perform(post("/api/patient/appointments").with(as("patient@hospital.com"))
                        .contentType(MediaType.APPLICATION_JSON).content("{\"reason\":\" \"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors", aMapWithSize(4)));
        for (String email : List.of("doctor@hospital.com", "admin@hospital.com")) {
            book(email, priya, null, "10:00").andExpect(status().isForbidden());
        }
    }
}
