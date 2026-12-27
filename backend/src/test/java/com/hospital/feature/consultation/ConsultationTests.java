package com.hospital.feature.consultation;

import com.hospital.model.Appointment;
import com.hospital.model.AppointmentStatus;
import com.hospital.model.Doctor;
import com.hospital.model.Prescription;
import com.hospital.model.Role;
import com.hospital.model.User;
import com.hospital.repository.AppointmentRepository;
import com.hospital.repository.DoctorRepository;
import com.hospital.repository.PrescriptionRepository;
import com.hospital.repository.UserRepository;
import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.Comparator;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class ConsultationTests {

    private static final String TODAY = "/api/doctor/appointments/today";
    private static final String PAST = "/api/doctor/appointments/past";
    private static final String VALID = """
            {"diagnosis":" Flu ","medicines":"Paracetamol 500 mg\\nVitamin C","notes":" "}""";

    private final LocalDate today = LocalDate.now();

    @Autowired
    MockMvc mvc;
    @Autowired
    UserRepository users;
    @Autowired
    DoctorRepository doctors;
    @Autowired
    AppointmentRepository appointments;
    @Autowired
    PrescriptionRepository prescriptions;

    private String token;
    private Doctor doctor;
    private Doctor otherDoctor;
    /** Has no appointments until a test adds one. */
    private User patient;

    @BeforeEach
    void setUp() throws Exception {
        token = tokenFor("doctor@hospital.com", "Doctor@123");
        doctor = doctorByEmail("doctor@hospital.com");
        otherDoctor = doctorByEmail("priya.iyer@hospital.com");

        patient = new User();
        patient.setFullName("Test Patient");
        patient.setEmail("consultation.test@example.com");
        patient.setPasswordHash("unused");
        patient.setRole(Role.PATIENT);
        patient.setDateOfBirth(LocalDate.of(1990, 1, 31));
        users.save(patient);
    }

    private Doctor doctorByEmail(String email) {
        return doctors.findByUserId(users.findByEmail(email).orElseThrow().getId()).orElseThrow();
    }

    private String tokenFor(String email, String password) throws Exception {
        String body = mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"%s\",\"password\":\"%s\"}".formatted(email, password)))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        return "Bearer " + JsonPath.read(body, "$.token");
    }

    private ResultActions send(MockHttpServletRequestBuilder request) throws Exception {
        return mvc.perform(request.header("Authorization", token));
    }

    private ResultActions prescribe(Long appointmentId, String body) throws Exception {
        return send(post("/api/doctor/appointments/" + appointmentId + "/prescription")
                .contentType(MediaType.APPLICATION_JSON).content(body));
    }

    private ResultActions history(Long patientId) throws Exception {
        return send(get("/api/doctor/patients/" + patientId + "/history"));
    }

    /** At 20:00 by default, which is outside the sample appointments. */
    private Appointment saved(Doctor owner, LocalDate date, AppointmentStatus status) {
        return saved(owner, date, LocalTime.of(20, 0), status);
    }

    private Appointment saved(Doctor owner, LocalDate date, LocalTime time, AppointmentStatus status) {
        Appointment appointment = new Appointment();
        appointment.setPatient(patient);
        appointment.setDoctor(owner);
        appointment.setDate(date);
        appointment.setStartTime(time);
        appointment.setReason("Test visit");
        appointment.setStatus(status);
        return appointments.save(appointment);
    }

    private List<Integer> ids(String path) throws Exception {
        return JsonPath.read(send(get(path)).andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString(), "$[*].id");
    }

    // Appointment lists

    @Test
    void todayListsOnlyOwnAppointmentsOfTodayInTimeOrder() throws Exception {
        Appointment late = saved(doctor, today, LocalTime.of(20, 30), AppointmentStatus.BOOKED);
        Appointment early = saved(doctor, today, LocalTime.of(6, 0), AppointmentStatus.BOOKED);
        Appointment yesterday = saved(doctor, today.minusDays(1), AppointmentStatus.BOOKED);
        Appointment tomorrow = saved(doctor, today.plusDays(1), AppointmentStatus.BOOKED);
        Appointment notMine = saved(otherDoctor, today, AppointmentStatus.BOOKED);

        List<Integer> ids = ids(TODAY);

        assertThat(ids).startsWith(early.getId().intValue()).endsWith(late.getId().intValue())
                .doesNotContain(yesterday.getId().intValue(), tomorrow.getId().intValue(),
                        notMine.getId().intValue());
        send(get(TODAY))
                .andExpect(jsonPath("$[0].patientName").value("Test Patient"))
                .andExpect(jsonPath("$[0].startTime").value("06:00:00"))
                .andExpect(jsonPath("$[0].status").value("BOOKED"))
                .andExpect(jsonPath("$[0].patient").doesNotExist());
    }

    @Test
    void pastListsOnlyOwnEarlierAppointmentsNewestFirst() throws Exception {
        Appointment yesterday = saved(doctor, today.minusDays(1), AppointmentStatus.BOOKED);
        Appointment oldest = saved(doctor, today.minusYears(2), AppointmentStatus.CANCELLED);
        Appointment current = saved(doctor, today, AppointmentStatus.BOOKED);
        Appointment notMine = saved(otherDoctor, today.minusDays(1), AppointmentStatus.COMPLETED);

        assertThat(ids(PAST)).startsWith(yesterday.getId().intValue()).endsWith(oldest.getId().intValue())
                .doesNotContain(current.getId().intValue(), notMine.getId().intValue());
        List<String> dates = JsonPath.read(send(get(PAST)).andReturn().getResponse().getContentAsString(),
                "$[*].date");
        assertThat(dates).isSortedAccordingTo(Comparator.reverseOrder());
    }

    // Patient history

    @Test
    void historyShowsCompletedVisitsToEveryDoctorWithPrescriptions() throws Exception {
        saved(doctor, today.plusDays(1), AppointmentStatus.BOOKED);
        saved(doctor, today.minusDays(5), AppointmentStatus.CANCELLED);
        saved(doctor, today.minusDays(9), AppointmentStatus.COMPLETED);
        Appointment recent = saved(otherDoctor, today.minusDays(2), AppointmentStatus.COMPLETED);
        Prescription prescription = new Prescription();
        prescription.setAppointment(recent);
        prescription.setDiagnosis("Eczema");
        prescription.setMedicines("Moisturiser");
        prescriptions.save(prescription);

        history(patient.getId()).andExpect(status().isOk())
                .andExpect(jsonPath("$.patientName").value("Test Patient"))
                .andExpect(jsonPath("$.dateOfBirth").value("1990-01-31"))
                .andExpect(jsonPath("$.passwordHash").doesNotExist())
                .andExpect(jsonPath("$.visits.length()").value(2))
                .andExpect(jsonPath("$.visits[0].id").value(recent.getId()))
                .andExpect(jsonPath("$.visits[0].doctorName").value("Dr. Priya Iyer"))
                .andExpect(jsonPath("$.visits[0].diagnosis").value("Eczema"))
                .andExpect(jsonPath("$.visits[1].diagnosis").isEmpty());
    }

    @Test
    void historyOfAnotherDoctorsPatientIsNotFound() throws Exception {
        saved(otherDoctor, today.minusDays(2), AppointmentStatus.COMPLETED);

        history(patient.getId()).andExpect(status().isNotFound());
        history(999_999L).andExpect(status().isNotFound());
    }

    @Test
    void aCancelledAppointmentGivesNoAccessToHistory() throws Exception {
        saved(doctor, today.minusDays(2), AppointmentStatus.CANCELLED);

        history(patient.getId()).andExpect(status().isNotFound());
    }

    // Prescription

    @Test
    void prescribingSavesItAndCompletesTheAppointment() throws Exception {
        Appointment appointment = saved(doctor, today, AppointmentStatus.BOOKED);

        prescribe(appointment.getId(), VALID).andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(appointment.getId()))
                .andExpect(jsonPath("$.diagnosis").value("Flu"))
                .andExpect(jsonPath("$.notes").isEmpty());
        appointments.flush();

        assertThat(appointment.getStatus()).isEqualTo(AppointmentStatus.COMPLETED);
        assertThat(prescriptions.findByAppointmentId(appointment.getId())).get()
                .extracting(Prescription::getMedicines).isEqualTo("Paracetamol 500 mg\nVitamin C");
        history(patient.getId()).andExpect(jsonPath("$.visits[0].diagnosis").value("Flu"));
    }

    @Test
    void anEarlierBookedAppointmentCanStillBePrescribed() throws Exception {
        prescribe(saved(doctor, today.minusDays(3), AppointmentStatus.BOOKED).getId(), VALID)
                .andExpect(status().isCreated());
    }

    @Test
    void aSecondPrescriptionIsRefused() throws Exception {
        Long id = saved(doctor, today, AppointmentStatus.BOOKED).getId();
        long before = prescriptions.count();

        prescribe(id, VALID).andExpect(status().isCreated());
        prescribe(id, VALID).andExpect(status().isConflict())
                .andExpect(jsonPath("$.message").value("This appointment is already completed"));

        assertThat(prescriptions.count()).isEqualTo(before + 1);
    }

    @ParameterizedTest
    @EnumSource(value = AppointmentStatus.class, names = {"COMPLETED", "CANCELLED"})
    void onlyBookedAppointmentsCanBePrescribed(AppointmentStatus status) throws Exception {
        Appointment appointment = saved(doctor, today, status);

        prescribe(appointment.getId(), VALID).andExpect(status().isConflict());

        assertThat(appointment.getStatus()).isEqualTo(status);
        assertThat(prescriptions.findByAppointmentId(appointment.getId())).isEmpty();
    }

    @Test
    void aFutureAppointmentCannotBePrescribed() throws Exception {
        Appointment appointment = saved(doctor, today.plusDays(1), AppointmentStatus.BOOKED);

        prescribe(appointment.getId(), VALID).andExpect(status().isConflict());
        assertThat(appointment.getStatus()).isEqualTo(AppointmentStatus.BOOKED);
    }

    @Test
    void anotherDoctorsAppointmentIsNotFound() throws Exception {
        Appointment appointment = saved(otherDoctor, today, AppointmentStatus.BOOKED);

        prescribe(appointment.getId(), VALID).andExpect(status().isNotFound());
        prescribe(999_999L, VALID).andExpect(status().isNotFound());
        assertThat(appointment.getStatus()).isEqualTo(AppointmentStatus.BOOKED);
    }

    @Test
    void invalidPrescriptionsAreRejectedWithFieldMessages() throws Exception {
        Appointment appointment = saved(doctor, today, AppointmentStatus.BOOKED);

        prescribe(appointment.getId(), "{\"diagnosis\":\" \"}").andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.diagnosis").value("Enter a diagnosis"))
                .andExpect(jsonPath("$.fieldErrors.medicines").value("Enter at least one medicine"));
        prescribe(appointment.getId(), "{\"diagnosis\":\"%s\",\"medicines\":\"%s\",\"notes\":\"%s\"}"
                .formatted("x".repeat(256), "x".repeat(2001), "x".repeat(2001)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.length()").value(3));
        assertThat(appointment.getStatus()).isEqualTo(AppointmentStatus.BOOKED);
    }

    @Test
    void patientsHaveNoAccess() throws Exception {
        Long id = saved(doctor, today, AppointmentStatus.BOOKED).getId();
        token = tokenFor("patient@hospital.com", "Patient@123");

        send(get(TODAY)).andExpect(status().isForbidden());
        send(get(PAST)).andExpect(status().isForbidden());
        history(patient.getId()).andExpect(status().isForbidden());
        prescribe(id, VALID).andExpect(status().isForbidden());
    }
}
