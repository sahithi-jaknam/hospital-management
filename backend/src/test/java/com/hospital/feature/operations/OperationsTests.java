package com.hospital.feature.operations;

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
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.YearMonth;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.not;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/** Each test uses its own new doctor, who works 09:00 to 12:00 every day, and the real AvailabilityService. */
@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class OperationsTests {

    private static final YearMonth MONTH = YearMonth.now().plusMonths(3);
    private static final LocalDate DAY = MONTH.atDay(10);
    private static final LocalTime NINE = LocalTime.of(9, 0);
    private static final LocalTime TEN = LocalTime.of(10, 0);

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
    @Autowired
    AppointmentRepository appointments;

    private String admin;
    private Doctor doctor;

    @BeforeEach
    void setUp() throws Exception {
        admin = tokenFor("admin@hospital.com", "Admin@123");
        doctor = newDoctor("ops.one@hospital.com");
    }

    // ---- Leave ----

    @Test
    void approvesTwoDaysAndSavesTheNote() throws Exception {
        LeaveRequest leave = leave(DAY, DAY.plusDays(1), LeaveStatus.PENDING);
        decide(leave, "approve", "{\"adminNote\":\"  Enjoy  \"}").andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("APPROVED"))
                .andExpect(jsonPath("$.adminNote").value("Enjoy"))
                .andExpect(jsonPath("$.bookedAppointments").value(0));
        assertThat(leave.getStatus()).isEqualTo(LeaveStatus.APPROVED);
    }

    @Test
    void thirdDayInAMonthIsRefusedAndStaysPending() throws Exception {
        leave(DAY, DAY.plusDays(1), LeaveStatus.APPROVED);
        LeaveRequest third = leave(DAY.plusDays(5), DAY.plusDays(5), LeaveStatus.PENDING);
        decide(third, "approve", "{}").andExpect(status().isConflict())
                .andExpect(jsonPath("$.message", containsString("2 already approved, 1 requested")));
        assertThat(third.getStatus()).isEqualTo(LeaveStatus.PENDING);
    }

    @Test
    void limitCountsDaysNotRequests() throws Exception {
        decide(leave(DAY, DAY.plusDays(2), LeaveStatus.PENDING), "approve", "{}").andExpect(status().isConflict());

        decide(leave(DAY, DAY, LeaveStatus.PENDING), "approve", "{}").andExpect(status().isOk());
        decide(leave(DAY.plusDays(3), DAY.plusDays(3), LeaveStatus.PENDING), "approve", "{}")
                .andExpect(status().isOk());
    }

    @Test
    void leaveCrossingTwoMonthsIsSplitBetweenThem() throws Exception {
        LocalDate lastDay = MONTH.atEndOfMonth();
        // Four days, but only two in each month
        LeaveRequest crossing = leave(lastDay.minusDays(1), lastDay.plusDays(2), LeaveStatus.PENDING);
        decide(crossing, "approve", "{}").andExpect(status().isOk());

        LocalDate nextMonth = lastDay.plusDays(15);
        decide(leave(nextMonth, nextMonth, LeaveStatus.PENDING), "approve", "{}").andExpect(status().isConflict());
        decide(leave(DAY, DAY, LeaveStatus.PENDING), "approve", "{}").andExpect(status().isConflict());
    }

    @Test
    void crossingLeaveIsRefusedWhenOnlyTheSecondMonthIsFull() throws Exception {
        LocalDate lastDay = MONTH.atEndOfMonth();
        leave(lastDay.plusDays(10), lastDay.plusDays(11), LeaveStatus.APPROVED);
        decide(leave(lastDay, lastDay.plusDays(1), LeaveStatus.PENDING), "approve", "{}")
                .andExpect(status().isConflict());
    }

    @Test
    void onlyApprovedLeaveOfTheSameDoctorCounts() throws Exception {
        leave(DAY, DAY.plusDays(1), LeaveStatus.REJECTED);
        leave(DAY.plusDays(3), DAY.plusDays(4), LeaveStatus.PENDING);
        Doctor own = doctor;
        doctor = newDoctor("ops.two@hospital.com");
        leave(DAY, DAY.plusDays(1), LeaveStatus.APPROVED);
        doctor = own;
        decide(leave(DAY.plusDays(6), DAY.plusDays(7), LeaveStatus.PENDING), "approve", "{}")
                .andExpect(status().isOk());
    }

    @Test
    void approvalTellsHowManyBookedVisitsAreAffected() throws Exception {
        visit(DAY, NINE, AppointmentStatus.BOOKED);
        visit(DAY.plusDays(1), NINE, AppointmentStatus.BOOKED);
        visit(DAY, TEN, AppointmentStatus.CANCELLED);
        visit(DAY.plusDays(2), NINE, AppointmentStatus.BOOKED);
        decide(leave(DAY, DAY.plusDays(1), LeaveStatus.PENDING), "approve", "{}").andExpect(status().isOk())
                .andExpect(jsonPath("$.bookedAppointments").value(2));
    }

    @Test
    void rejectWorksWithoutABodyAndDecidedRequestsAreFinal() throws Exception {
        LeaveRequest leave = leave(DAY, DAY.plusDays(9), LeaveStatus.PENDING);
        mvc.perform(post("/api/admin/leave-requests/" + leave.getId() + "/reject").header("Authorization", admin))
                .andExpect(status().isOk()).andExpect(jsonPath("$.status").value("REJECTED"));

        decide(leave, "approve", "{}").andExpect(status().isConflict())
                .andExpect(jsonPath("$.message").value("This request was already rejected"));
        decide(leave, "reject", "{}").andExpect(status().isConflict());
        assertThat(leave.getStatus()).isEqualTo(LeaveStatus.REJECTED);
    }

    @Test
    void unknownRequestAndLongNoteAreRefused() throws Exception {
        mvc.perform(post("/api/admin/leave-requests/999999/approve").header("Authorization", admin))
                .andExpect(status().isNotFound());
        decide(leave(DAY, DAY, LeaveStatus.PENDING), "approve", "{\"adminNote\":\"" + "x".repeat(256) + "\"}")
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.fieldErrors.adminNote").exists());
    }

    @Test
    void leaveListCanBeFilteredByStatus() throws Exception {
        int pending = leave(DAY, DAY, LeaveStatus.PENDING).getId().intValue();
        int approved = leave(DAY.plusDays(1), DAY.plusDays(1), LeaveStatus.APPROVED).getId().intValue();
        load("/leave-requests?status=PENDING").andExpect(status().isOk())
                .andExpect(jsonPath("$[*].id", hasItem(pending)))
                .andExpect(jsonPath("$[*].id", not(hasItem(approved))));
        load("/leave-requests").andExpect(jsonPath("$.length()").value((int) leaveRequests.count()));
        load("/leave-requests?status=NOPE").andExpect(status().isBadRequest());
    }

    // ---- Appointments ----

    @Test
    void listsOnlyBookedAppointmentsInsideTheDates() throws Exception {
        LocalDate day = LocalDate.now().plusYears(3);
        visit(day, TEN, AppointmentStatus.BOOKED);
        visit(day, NINE, AppointmentStatus.BOOKED);
        visit(day, LocalTime.of(11, 0), AppointmentStatus.CANCELLED);
        visit(day.plusDays(1), NINE, AppointmentStatus.BOOKED);
        load("/appointments?from=" + day + "&to=" + day).andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[0].startTime").value("09:00:00"));
        load("/appointments?from=" + day).andExpect(jsonPath("$.length()").value(3));
        load("/appointments?from=" + day + "&to=" + day.minusDays(1)).andExpect(status().isBadRequest());
    }

    @Test
    void rescheduleMovesTheVisitAndFreesTheOldTime() throws Exception {
        Appointment moved = visit(DAY, NINE, AppointmentStatus.BOOKED);
        reschedule(moved, DAY.plusDays(1), "10:30:00").andExpect(status().isOk())
                .andExpect(jsonPath("$.date").value(DAY.plusDays(1).toString()))
                .andExpect(jsonPath("$.startTime").value("10:30:00"));
        assertThat(moved.getDoctor()).isEqualTo(doctor);

        // The old time can be taken by another visit
        reschedule(visit(DAY, TEN, AppointmentStatus.BOOKED), DAY, "09:00:00").andExpect(status().isOk());
    }

    @Test
    void rescheduleToATakenSlotIsRefused() throws Exception {
        visit(DAY, TEN, AppointmentStatus.BOOKED);
        Appointment appointment = visit(DAY, NINE, AppointmentStatus.BOOKED);
        reschedule(appointment, DAY, "10:00:00").andExpect(status().isConflict())
                .andExpect(jsonPath("$.message", containsString("already booked")));
        assertThat(appointment.getStartTime()).isEqualTo(NINE);
    }

    @Test
    void rescheduleFollowsTheAvailabilityRules() throws Exception {
        leave(DAY.plusDays(1), DAY.plusDays(1), LeaveStatus.APPROVED);
        Appointment appointment = visit(DAY, NINE, AppointmentStatus.BOOKED);
        reschedule(appointment, DAY.plusDays(1), "09:00:00").andExpect(status().isConflict());
        reschedule(appointment, DAY, "15:00:00").andExpect(status().isConflict());
        reschedule(appointment, DAY, "09:15:00").andExpect(status().isBadRequest());
        reschedule(appointment, LocalDate.now().minusDays(1), "09:00:00").andExpect(status().isBadRequest());
        reschedule(appointment, DAY, "09:00:00").andExpect(status().isConflict())
                .andExpect(jsonPath("$.message", containsString("already at this time")));
    }

    @Test
    void rescheduleIsRefusedWhenThePatientIsBusy() throws Exception {
        Appointment appointment = visit(DAY, NINE, AppointmentStatus.BOOKED);
        doctor = newDoctor("ops.two@hospital.com");
        visit(DAY, TEN, AppointmentStatus.BOOKED);
        reschedule(appointment, DAY, "10:00:00").andExpect(status().isConflict())
                .andExpect(jsonPath("$.message").value("The patient already has another appointment at this time"));
    }

    @Test
    void onlyBookedVisitsOfActiveDoctorsCanBeMoved() throws Exception {
        reschedule(visit(DAY, NINE, AppointmentStatus.CANCELLED), DAY, "10:00:00").andExpect(status().isConflict());
        reschedule(visit(DAY, NINE, AppointmentStatus.COMPLETED), DAY, "10:00:00").andExpect(status().isConflict());

        Appointment appointment = visit(DAY.plusDays(1), NINE, AppointmentStatus.BOOKED);
        doctor.getUser().setActive(false);
        reschedule(appointment, DAY, "10:00:00").andExpect(status().isConflict())
                .andExpect(jsonPath("$.message", containsString("inactive")));
    }

    @Test
    void rescheduleNeedsAKnownVisitADateAndATime() throws Exception {
        Appointment appointment = visit(DAY, NINE, AppointmentStatus.BOOKED);
        send(put("/api/admin/appointments/" + appointment.getId() + "/reschedule"), "{}")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.date").exists())
                .andExpect(jsonPath("$.fieldErrors.startTime").exists());
        send(put("/api/admin/appointments/999999/reschedule"),
                "{\"date\":\"" + DAY + "\",\"startTime\":\"10:00:00\"}").andExpect(status().isNotFound());
    }

    @Test
    void slotsShowOnlyFreeTimesOfTheSameDoctor() throws Exception {
        Appointment appointment = visit(DAY, NINE, AppointmentStatus.BOOKED);
        String url = "/appointments/" + appointment.getId() + "/slots?date=";
        load(url + DAY).andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(5))
                .andExpect(jsonPath("$[0]").value("09:30:00"));
        leave(DAY.plusDays(1), DAY.plusDays(1), LeaveStatus.APPROVED);
        load(url + DAY.plusDays(1)).andExpect(jsonPath("$.length()").value(0));
    }

    // ---- Access ----

    @Test
    void onlyAdminsMayUseTheseUrls() throws Exception {
        LeaveRequest leave = leave(DAY, DAY, LeaveStatus.PENDING);
        String doctorToken = tokenFor("doctor@hospital.com", "Doctor@123");
        mvc.perform(get("/api/admin/leave-requests")).andExpect(status().isUnauthorized());
        mvc.perform(get("/api/admin/appointments").header("Authorization", doctorToken))
                .andExpect(status().isForbidden());
        mvc.perform(post("/api/admin/leave-requests/" + leave.getId() + "/approve")
                .header("Authorization", doctorToken)).andExpect(status().isForbidden());
        assertThat(leave.getStatus()).isEqualTo(LeaveStatus.PENDING);
    }

    // ---- Helpers ----

    private String tokenFor(String email, String password) throws Exception {
        String body = mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"%s\",\"password\":\"%s\"}".formatted(email, password)))
                .andReturn().getResponse().getContentAsString();
        return "Bearer " + JsonPath.read(body, "$.token");
    }

    private ResultActions load(String path) throws Exception {
        return mvc.perform(get("/api/admin" + path).header("Authorization", admin));
    }

    private ResultActions send(MockHttpServletRequestBuilder request,
                               String body) throws Exception {
        return mvc.perform(request.header("Authorization", admin)
                .contentType(MediaType.APPLICATION_JSON).content(body));
    }

    private ResultActions decide(LeaveRequest leave, String decision, String body) throws Exception {
        return send(post("/api/admin/leave-requests/" + leave.getId() + "/" + decision), body);
    }

    private ResultActions reschedule(Appointment appointment, LocalDate date, String time) throws Exception {
        return send(put("/api/admin/appointments/" + appointment.getId() + "/reschedule"),
                "{\"date\":\"%s\",\"startTime\":\"%s\"}".formatted(date, time));
    }

    private Doctor newDoctor(String email) {
        User user = new User();
        user.setFullName("Dr. Test");
        user.setEmail(email);
        user.setPasswordHash("unused");
        user.setRole(Role.DOCTOR);
        Doctor created = new Doctor();
        created.setUser(users.save(user));
        created.setDepartment("Oncology");
        created.setSpecialization("Specialist");
        created.setConsultationFee(BigDecimal.valueOf(500));
        doctors.save(created);
        for (DayOfWeek day : DayOfWeek.values()) {
            WorkingHours hours = new WorkingHours();
            hours.setDoctor(created);
            hours.setDayOfWeek(day);
            hours.setStartTime(NINE);
            hours.setEndTime(LocalTime.NOON);
            workingHours.save(hours);
        }
        return created;
    }

    private LeaveRequest leave(LocalDate start, LocalDate end, LeaveStatus status) {
        LeaveRequest leave = new LeaveRequest();
        leave.setDoctor(doctor);
        leave.setStartDate(start);
        leave.setEndDate(end);
        leave.setReason("Test");
        leave.setStatus(status);
        return leaveRequests.save(leave);
    }

    private Appointment visit(LocalDate date, LocalTime time, AppointmentStatus status) {
        Appointment appointment = new Appointment();
        appointment.setPatient(users.findByEmail("patient@hospital.com").orElseThrow());
        appointment.setDoctor(doctor);
        appointment.setDate(date);
        appointment.setStartTime(time);
        appointment.setStatus(status);
        return appointments.save(appointment);
    }
}
