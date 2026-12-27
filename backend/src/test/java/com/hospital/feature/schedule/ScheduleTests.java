package com.hospital.feature.schedule;

import com.hospital.model.Doctor;
import com.hospital.model.LeaveRequest;
import com.hospital.model.LeaveStatus;
import com.hospital.model.WorkingHours;
import com.hospital.repository.DoctorRepository;
import com.hospital.repository.LeaveRequestRepository;
import com.hospital.repository.UserRepository;
import com.hospital.repository.WorkingHoursRepository;
import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.transaction.annotation.Transactional;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalTime;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class ScheduleTests {

    private static final String HOURS = "/api/doctor/working-hours";
    private static final String LEAVE = "/api/doctor/leave-requests";

    /** Far from the sample leave, so only leave created by a test can overlap. */
    private final LocalDate start = LocalDate.now().plusDays(100);

    @Autowired
    MockMvc mvc;
    @Autowired
    UserRepository users;
    @Autowired
    DoctorRepository doctors;
    @Autowired
    WorkingHoursRepository workingHours;
    @Autowired
    LeaveRequestRepository leaveRequests;

    private String token;
    private Doctor doctor;
    private Doctor otherDoctor;

    @BeforeEach
    void logIn() throws Exception {
        token = tokenFor("doctor@hospital.com", "Doctor@123");
        doctor = doctorByEmail("doctor@hospital.com");
        otherDoctor = doctorByEmail("priya.iyer@hospital.com");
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

    private ResultActions putHours(String body) throws Exception {
        return send(put(HOURS).contentType(MediaType.APPLICATION_JSON).content(body));
    }

    private ResultActions postLeave(LocalDate from, LocalDate to, String reason) throws Exception {
        return send(post(LEAVE).contentType(MediaType.APPLICATION_JSON).content(
                "{\"startDate\":\"%s\",\"endDate\":\"%s\",\"reason\":\"%s\"}".formatted(from, to, reason)));
    }

    private LeaveRequest savedLeave(Doctor owner, LocalDate from, LocalDate to, LeaveStatus status) {
        LeaveRequest leave = new LeaveRequest();
        leave.setDoctor(owner);
        leave.setStartDate(from);
        leave.setEndDate(to);
        leave.setReason("Test leave");
        leave.setStatus(status);
        return leaveRequests.save(leave);
    }

    // Working hours

    @Test
    void weekIsListedFromMonday() throws Exception {
        send(get(HOURS)).andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(7))
                .andExpect(jsonPath("$[0].dayOfWeek").value("MONDAY"))
                .andExpect(jsonPath("$[0].startTime").value("09:00:00"))
                .andExpect(jsonPath("$[6].dayOfWeek").value("SUNDAY"));
    }

    @Test
    void savingUpdatesExistingRowsAndRemovesMissingDays() throws Exception {
        Long mondayId = workingHours.findByDoctorIdAndDayOfWeek(doctor.getId(), DayOfWeek.MONDAY)
                .orElseThrow().getId();
        int otherDoctorDays = workingHours.findByDoctorId(otherDoctor.getId()).size();

        putHours("""
                [{"dayOfWeek":"TUESDAY","startTime":"10:00:00","endTime":"14:00:00"},
                 {"dayOfWeek":"MONDAY","startTime":"08:30:00","endTime":"12:30:00"}]""")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[0].dayOfWeek").value("MONDAY"))
                .andExpect(jsonPath("$[0].startTime").value("08:30:00"));
        workingHours.flush();

        WorkingHours monday = workingHours.findByDoctorIdAndDayOfWeek(doctor.getId(), DayOfWeek.MONDAY).orElseThrow();
        assertThat(monday.getId()).isEqualTo(mondayId);
        assertThat(monday.getEndTime()).isEqualTo(LocalTime.of(12, 30));
        assertThat(workingHours.findByDoctorId(doctor.getId())).hasSize(2);
        assertThat(workingHours.findByDoctorId(otherDoctor.getId())).hasSize(otherDoctorDays);
    }

    @Test
    void aDayOffCanBecomeAWorkingDayAgain() throws Exception {
        putHours("[]").andExpect(status().isOk()).andExpect(jsonPath("$").isEmpty());
        workingHours.flush();
        assertThat(workingHours.findByDoctorId(doctor.getId())).isEmpty();

        putHours("[{\"dayOfWeek\":\"SUNDAY\",\"startTime\":\"09:00:00\",\"endTime\":\"09:30:00\"}]")
                .andExpect(status().isOk());
        workingHours.flush();
        assertThat(workingHours.findByDoctorId(doctor.getId())).hasSize(1);
    }

    @ParameterizedTest
    @CsvSource({
            "09:00:00, 09:00:00, End time must be after start time",
            "17:00:00, 09:00:00, End time must be after start time",
            "09:15:00, 17:00:00, Times must be on the hour or half hour",
            "09:00:00, 17:00:01, Times must be on the hour or half hour"})
    void invalidTimesAreRejected(String from, String to, String message) throws Exception {
        putHours("[{\"dayOfWeek\":\"MONDAY\",\"startTime\":\"%s\",\"endTime\":\"%s\"}]".formatted(from, to))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value(message));
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "[null]",
            "[{\"dayOfWeek\":\"MONDAY\",\"startTime\":\"09:00:00\"}]",
            "[{\"dayOfWeek\":\"FUNDAY\",\"startTime\":\"09:00:00\",\"endTime\":\"17:00:00\"}]",
            "[{\"dayOfWeek\":\"MONDAY\",\"startTime\":\"09:00:00\",\"endTime\":\"12:00:00\"},"
                    + "{\"dayOfWeek\":\"MONDAY\",\"startTime\":\"13:00:00\",\"endTime\":\"17:00:00\"}]"})
    void incompleteOrRepeatedDaysAreRejected(String body) throws Exception {
        putHours(body).andExpect(status().isBadRequest());
        assertThat(workingHours.findByDoctorId(doctor.getId())).hasSize(7);
    }

    // Leave

    @Test
    void leaveIsCreatedAsPendingEvenIfAStatusIsSent() throws Exception {
        send(post(LEAVE).contentType(MediaType.APPLICATION_JSON).content("""
                {"startDate":"%s","endDate":"%s","reason":"  Family trip ","status":"APPROVED"}"""
                .formatted(start, start.plusDays(1))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("PENDING"))
                .andExpect(jsonPath("$.reason").value("Family trip"));

        send(get(LEAVE)).andExpect(status().isOk())
                .andExpect(jsonPath("$[0].startDate").value(start.toString()));
    }

    @Test
    void leaveMayStartTodayButNotEarlier() throws Exception {
        LocalDate today = LocalDate.now();
        postLeave(today.minusDays(1), today, "Late").andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.startDate").value("Leave must start today or later"));
        postLeave(today, today, "Unwell").andExpect(status().isCreated());
    }

    @Test
    void leaveNeedsDatesInOrderAndAReason() throws Exception {
        postLeave(start, start.minusDays(1), "Backwards").andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("The last day cannot be before the first day"));
        postLeave(start, start, " ").andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.reason").exists());
        postLeave(start, start, "x".repeat(256)).andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.reason").exists());
        send(post(LEAVE).contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.startDate").exists())
                .andExpect(jsonPath("$.fieldErrors.endDate").exists());
    }

    @ParameterizedTest
    @EnumSource(value = LeaveStatus.class, names = {"PENDING", "APPROVED"})
    void leaveCannotOverlapAnotherPendingOrApprovedRequest(LeaveStatus status) throws Exception {
        savedLeave(doctor, start, start.plusDays(2), status);

        postLeave(start.plusDays(2), start.plusDays(4), "Shares the last day").andExpect(status().isConflict());
        postLeave(start.minusDays(2), start, "Shares the first day").andExpect(status().isConflict());
        postLeave(start.plusDays(1), start.plusDays(1), "Inside").andExpect(status().isConflict());
        postLeave(start.minusDays(1), start.plusDays(5), "Around").andExpect(status().isConflict());
        postLeave(start.plusDays(3), start.plusDays(3), "Day after").andExpect(status().isCreated());
        postLeave(start.minusDays(1), start.minusDays(1), "Day before").andExpect(status().isCreated());
    }

    @Test
    void rejectedLeaveAndOtherDoctorsLeaveDoNotBlockARequest() throws Exception {
        savedLeave(doctor, start, start, LeaveStatus.REJECTED);
        savedLeave(otherDoctor, start, start, LeaveStatus.APPROVED);

        postLeave(start, start, "Second try").andExpect(status().isCreated());
    }

    @Test
    void onlyOwnLeaveIsListed() throws Exception {
        LeaveRequest mine = savedLeave(doctor, start, start, LeaveStatus.REJECTED);
        mine.setAdminNote("Too many doctors away");
        savedLeave(otherDoctor, start.plusDays(1), start.plusDays(1), LeaveStatus.PENDING);

        send(get(LEAVE)).andExpect(status().isOk())
                .andExpect(jsonPath("$.length()")
                        .value(leaveRequests.findByDoctorIdOrderByStartDateDesc(doctor.getId()).size()))
                .andExpect(jsonPath("$[0].id").value(mine.getId()))
                .andExpect(jsonPath("$[0].adminNote").value("Too many doctors away"))
                .andExpect(jsonPath("$[0].doctor").doesNotExist());
    }

    @Test
    void pendingLeaveCanBeWithdrawn() throws Exception {
        Long id = savedLeave(doctor, start, start, LeaveStatus.PENDING).getId();

        send(delete(LEAVE + "/" + id)).andExpect(status().isNoContent());

        assertThat(leaveRequests.existsById(id)).isFalse();
        send(delete(LEAVE + "/" + id)).andExpect(status().isNotFound());
    }

    @ParameterizedTest
    @EnumSource(value = LeaveStatus.class, names = {"APPROVED", "REJECTED"})
    void decidedLeaveCannotBeWithdrawn(LeaveStatus status) throws Exception {
        Long id = savedLeave(doctor, start, start, status).getId();

        send(delete(LEAVE + "/" + id)).andExpect(status().isConflict());
        assertThat(leaveRequests.existsById(id)).isTrue();
    }

    @Test
    void anotherDoctorsLeaveCannotBeWithdrawn() throws Exception {
        Long id = savedLeave(otherDoctor, start, start, LeaveStatus.PENDING).getId();

        send(delete(LEAVE + "/" + id)).andExpect(status().isNotFound());
        assertThat(leaveRequests.existsById(id)).isTrue();
    }

    @Test
    void patientsHaveNoAccess() throws Exception {
        token = tokenFor("patient@hospital.com", "Patient@123");
        send(get(HOURS)).andExpect(status().isForbidden());
        send(get(LEAVE)).andExpect(status().isForbidden());
    }
}
