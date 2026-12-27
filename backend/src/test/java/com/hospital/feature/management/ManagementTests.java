package com.hospital.feature.management;

import com.hospital.model.*;
import com.hospital.repository.*;
import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class ManagementTests {

    /** Far from the sample data, so counts in this period are only what a test adds. */
    private static final LocalDate PAST = LocalDate.of(2001, 3, 10);

    @Autowired
    MockMvc mvc;
    @Autowired
    UserRepository users;
    @Autowired
    DoctorRepository doctors;
    @Autowired
    AppointmentRepository appointments;
    @Autowired
    PaymentRepository payments;

    private String admin;

    @BeforeEach
    void logInAsAdmin() throws Exception {
        admin = tokenFor("admin@hospital.com", "Admin@123");
    }

    // ---- Doctors ----

    @Test
    void createStoresLowerCaseEmailAndHashedPasswordAndDoctorCanLogIn() throws Exception {
        create("New.Doctor@Hospital.com", "Neurology")
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").isNumber())
                .andExpect(jsonPath("$.email").value("new.doctor@hospital.com"))
                .andExpect(jsonPath("$.active").value(true))
                .andExpect(jsonPath("$.password").doesNotExist())
                .andExpect(jsonPath("$.passwordHash").doesNotExist());

        User saved = users.findByEmail("new.doctor@hospital.com").orElseThrow();
        assertThat(saved.getRole()).isEqualTo(Role.DOCTOR);
        assertThat(saved.getPasswordHash()).startsWith("$2").doesNotContain("Secret@123");
        assertThat(doctors.findByUserId(saved.getId())).isPresent();
        login("new.doctor@hospital.com", "Secret@123").andExpect(status().isOk())
                .andExpect(jsonPath("$.user.role").value("DOCTOR"));
    }

    @Test
    void createRejectsUsedEmailWhateverItsCase() throws Exception {
        long before = doctors.count();
        create("DOCTOR@hospital.com", "Neurology").andExpect(status().isConflict())
                .andExpect(jsonPath("$.message").value("An account with this email already exists"));
        create("patient@hospital.com", "Neurology").andExpect(status().isConflict());
        assertThat(doctors.count()).isEqualTo(before);
    }

    @Test
    void createReportsEveryInvalidField() throws Exception {
        send(post("/api/admin/doctors"), """
                {"email":"nope","password":"short","fullName":" ","phone":"abc","department":"",
                 "specialization":"","experienceYears":-1,"consultationFee":-5}""")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.length()").value(8));
    }

    @Test
    void departmentReusesTheExistingSpelling() throws Exception {
        create("one@hospital.com", " cardiology ").andExpect(jsonPath("$.department").value("Cardiology"));
        create("two@hospital.com", "Oncology").andExpect(jsonPath("$.department").value("Oncology"));
    }

    @Test
    void updateChangesTheProfileButNotTheLogin() throws Exception {
        Doctor doctor = demoDoctor();
        String hash = doctor.getUser().getPasswordHash();

        send(put("/api/admin/doctors/" + doctor.getId()), body("other@hospital.com", "Neurology"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.fullName").value("Dr. New"))
                .andExpect(jsonPath("$.department").value("Neurology"))
                .andExpect(jsonPath("$.consultationFee").value(650.5))
                .andExpect(jsonPath("$.email").value("doctor@hospital.com"));
        assertThat(doctor.getUser().getPasswordHash()).isEqualTo(hash);

        send(put("/api/admin/doctors/" + doctor.getId()), "{\"fullName\":\"\"}")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.fullName").exists())
                .andExpect(jsonPath("$.fieldErrors.email").doesNotExist());
    }

    @Test
    void deactivatedDoctorCannotLogInButStaysListedWithPastVisits() throws Exception {
        Doctor doctor = demoDoctor();
        String doctorToken = tokenFor("doctor@hospital.com", "Doctor@123");
        long visits = appointments.findByDoctorIdOrderByDateDescStartTimeDesc(doctor.getId()).size();

        setActive(doctor.getId(), "false").andExpect(status().isOk())
                .andExpect(jsonPath("$.active").value(false));
        login("doctor@hospital.com", "Doctor@123").andExpect(status().isUnauthorized());
        mvc.perform(get("/api/auth/me").header("Authorization", doctorToken)).andExpect(status().isUnauthorized());
        load("/api/admin/doctors").andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value((int) doctors.count()))
                .andExpect(jsonPath("$[?(@.id == %d)].active".formatted(doctor.getId())).value(false));
        assertThat(appointments.findByDoctorIdOrderByDateDescStartTimeDesc(doctor.getId())).hasSize((int) visits);

        setActive(doctor.getId(), "true").andExpect(jsonPath("$.active").value(true));
        login("doctor@hospital.com", "Doctor@123").andExpect(status().isOk());
    }

    @Test
    void activeIsRequiredAndUnknownDoctorsAreNotFound() throws Exception {
        setActive(demoDoctor().getId(), "null").andExpect(status().isBadRequest());
        setActive(999_999L, "false").andExpect(status().isNotFound());
        send(put("/api/admin/doctors/999999"), body("x@hospital.com", "Neurology")).andExpect(status().isNotFound());
    }

    @Test
    void upcomingAppointmentsCountsOnlyBookedFromToday() throws Exception {
        Doctor doctor = newDoctor("Oncology");
        LocalDate today = LocalDate.now();
        visit(doctor, today, 9, AppointmentStatus.BOOKED);
        visit(doctor, today.plusDays(5), 9, AppointmentStatus.BOOKED);
        visit(doctor, today.plusDays(5), 10, AppointmentStatus.CANCELLED);
        visit(doctor, today.minusDays(1), 9, AppointmentStatus.BOOKED);

        load("/api/admin/doctors")
                .andExpect(jsonPath("$[?(@.id == %d)].upcomingAppointments".formatted(doctor.getId())).value(2));
    }

    // ---- Dashboards ----

    @Test
    void departmentsCountActiveDoctorsCompletedVisitsAndPaidRevenueOnly() throws Exception {
        Doctor first = newDoctor("Oncology");
        Doctor inactive = newDoctor("Oncology");
        inactive.getUser().setActive(false);
        pay(visit(first, PAST, 9, AppointmentStatus.COMPLETED), "500.50", PaymentStatus.PAID);
        pay(visit(inactive, PAST, 9, AppointmentStatus.COMPLETED), "300", PaymentStatus.PAID);
        pay(visit(first, PAST, 10, AppointmentStatus.COMPLETED), "900", PaymentStatus.PENDING);
        visit(first, PAST, 11, AppointmentStatus.CANCELLED);
        visit(first, PAST, 12, AppointmentStatus.BOOKED);

        String row = "$[?(@.department == 'Oncology')]";
        load("/api/admin/dashboards/departments").andExpect(status().isOk())
                .andExpect(jsonPath(row + ".doctors").value(1))
                .andExpect(jsonPath(row + ".completedVisits").value(3))
                .andExpect(jsonPath(row + ".paidRevenue").value(800.5));
    }

    @Test
    void departmentWithoutVisitsShowsZeros() throws Exception {
        newDoctor("Oncology");
        String row = "$[?(@.department == 'Oncology')]";
        load("/api/admin/dashboards/departments")
                .andExpect(jsonPath(row + ".completedVisits").value(0))
                .andExpect(jsonPath(row + ".paidRevenue").value(0));
    }

    @Test
    void doctorVisitsIncludesBothEndDatesAndOnlyCompletedVisits() throws Exception {
        Doctor doctor = newDoctor("Oncology");
        visit(doctor, PAST, 9, AppointmentStatus.COMPLETED);
        visit(doctor, PAST.plusDays(4), 9, AppointmentStatus.COMPLETED);
        visit(doctor, PAST.minusDays(1), 9, AppointmentStatus.COMPLETED);
        visit(doctor, PAST.plusDays(5), 9, AppointmentStatus.COMPLETED);
        visit(doctor, PAST.plusDays(1), 9, AppointmentStatus.CANCELLED);
        visit(doctor, PAST.plusDays(1), 10, AppointmentStatus.BOOKED);

        String url = "/api/admin/dashboards/doctor-visits";
        load(url + "?from=" + PAST + "&to=" + PAST.plusDays(4)).andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(doctor.getId()))
                .andExpect(jsonPath("$[0].completedVisits").value(2))
                .andExpect(jsonPath("$[1].completedVisits").value(0));
        load(url).andExpect(status().isOk())
                .andExpect(jsonPath("$[?(@.id == %d)].completedVisits".formatted(doctor.getId())).value(4));
    }

    @Test
    void doctorVisitsKeepsInactiveDoctorsOnlyWhenTheyHaveVisits() throws Exception {
        Doctor withVisit = newDoctor("Oncology");
        Doctor without = newDoctor("Oncology");
        visit(withVisit, PAST, 9, AppointmentStatus.COMPLETED);
        withVisit.getUser().setActive(false);
        without.getUser().setActive(false);

        String body = load("/api/admin/dashboards/doctor-visits?from=" + PAST + "&to=" + PAST)
                .andReturn().getResponse().getContentAsString();
        List<Integer> ids = JsonPath.read(body, "$[*].id");
        assertThat(ids).contains(withVisit.getId().intValue()).doesNotContain(without.getId().intValue());
    }

    @Test
    void doctorVisitsRejectsReversedOrInvalidDates() throws Exception {
        load("/api/admin/dashboards/doctor-visits?from=2026-02-02&to=2026-02-01").andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("The start date must not be after the end date"));
        load("/api/admin/dashboards/doctor-visits?from=nonsense").andExpect(status().isBadRequest());
    }

    // ---- Access ----

    @Test
    void onlyAdminsMayUseTheseUrls() throws Exception {
        String doctor = tokenFor("doctor@hospital.com", "Doctor@123");
        String patient = tokenFor("patient@hospital.com", "Patient@123");
        for (String url : List.of("/doctors", "/dashboards/departments", "/dashboards/doctor-visits")) {
            mvc.perform(get("/api/admin" + url)).andExpect(status().isUnauthorized());
            mvc.perform(get("/api/admin" + url).header("Authorization", doctor)).andExpect(status().isForbidden());
            mvc.perform(get("/api/admin" + url).header("Authorization", patient)).andExpect(status().isForbidden());
        }
    }

    // ---- Helpers ----

    private ResultActions login(String email, String password) throws Exception {
        return mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                .content("{\"email\":\"%s\",\"password\":\"%s\"}".formatted(email, password)));
    }

    private String tokenFor(String email, String password) throws Exception {
        return "Bearer " + JsonPath.read(
                login(email, password).andReturn().getResponse().getContentAsString(), "$.token");
    }

    private ResultActions load(String url) throws Exception {
        return mvc.perform(get(url).header("Authorization", admin));
    }

    private ResultActions send(MockHttpServletRequestBuilder request, String body) throws Exception {
        return mvc.perform(request.header("Authorization", admin)
                .contentType(MediaType.APPLICATION_JSON).content(body));
    }

    private ResultActions create(String email, String department) throws Exception {
        return send(post("/api/admin/doctors"), body(email, department));
    }

    private ResultActions setActive(Long id, String active) throws Exception {
        return send(put("/api/admin/doctors/" + id + "/active"), "{\"active\":" + active + "}");
    }

    private String body(String email, String department) {
        return """
                {"email":"%s","password":"Secret@123","fullName":"Dr. New","phone":"9876543210",
                 "department":"%s","specialization":"Specialist","qualification":"MD",
                 "experienceYears":5,"consultationFee":650.50,"bio":""}""".formatted(email, department);
    }

    private Doctor demoDoctor() {
        return doctors.findByUserId(users.findByEmail("doctor@hospital.com").orElseThrow().getId()).orElseThrow();
    }

    private Doctor newDoctor(String department) {
        User user = new User();
        user.setFullName("Dr. Test");
        user.setEmail("test" + users.count() + "@hospital.com");
        user.setPasswordHash("unused");
        user.setRole(Role.DOCTOR);
        Doctor doctor = new Doctor();
        doctor.setUser(users.save(user));
        doctor.setDepartment(department);
        doctor.setSpecialization("Specialist");
        doctor.setConsultationFee(BigDecimal.valueOf(500));
        return doctors.save(doctor);
    }

    private Appointment visit(Doctor doctor, LocalDate date, int hour, AppointmentStatus status) {
        Appointment appointment = new Appointment();
        appointment.setPatient(users.findByEmail("patient@hospital.com").orElseThrow());
        appointment.setDoctor(doctor);
        appointment.setDate(date);
        appointment.setStartTime(LocalTime.of(hour, 0));
        appointment.setStatus(status);
        return appointments.save(appointment);
    }

    private void pay(Appointment appointment, String amount, PaymentStatus status) {
        Payment payment = new Payment();
        payment.setAppointment(appointment);
        payment.setAmount(new BigDecimal(amount));
        payment.setStatus(status);
        payments.save(payment);
    }
}
