package com.hospital.feature.booking;

import com.hospital.model.*;
import com.hospital.repository.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.temporal.TemporalAdjusters;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.Mockito.*;

/** Plain unit tests: the doctor works Mondays 10:00 to 12:00. */
class AvailabilityServiceTests {

    private static final Long DOCTOR = 1L;
    private static final LocalDate MONDAY =
            LocalDate.now().plusWeeks(1).with(TemporalAdjusters.nextOrSame(DayOfWeek.MONDAY));

    private final DoctorRepository doctors = mock();
    private final WorkingHoursRepository workingHours = mock();
    private final LeaveRequestRepository leaveRequests = mock();
    private final AppointmentRepository appointments = mock();
    private final AvailabilityService service =
            new AvailabilityService(doctors, workingHours, leaveRequests, appointments);
    private final Doctor doctor = new Doctor();

    @BeforeEach
    void setUp() {
        doctor.setUser(new User());
        WorkingHours hours = new WorkingHours();
        hours.setStartTime(LocalTime.of(10, 0));
        hours.setEndTime(LocalTime.of(12, 0));
        when(doctors.findById(DOCTOR)).thenReturn(Optional.of(doctor));
        when(workingHours.findByDoctorIdAndDayOfWeek(DOCTOR, DayOfWeek.MONDAY)).thenReturn(Optional.of(hours));
    }

    private void expect(HttpStatus status, LocalDate date, int hour, int minute) {
        assertThatThrownBy(() -> service.requireAvailable(DOCTOR, date, LocalTime.of(hour, minute)))
                .isInstanceOfSatisfying(ResponseStatusException.class,
                        e -> assertThat(e.getStatusCode()).isEqualTo(status));
    }

    private void appointmentAt(int hour, AppointmentStatus status) {
        Appointment appointment = new Appointment();
        appointment.setStartTime(LocalTime.of(hour, 0));
        appointment.setStatus(status);
        when(appointments.findByDoctorIdAndDateOrderByStartTime(DOCTOR, MONDAY)).thenReturn(List.of(appointment));
    }

    @Test
    void acceptsFirstAndLastSlotOfTheDay() {
        assertThatCode(() -> service.requireAvailable(DOCTOR, MONDAY, LocalTime.of(10, 0))).doesNotThrowAnyException();
        assertThatCode(() -> service.requireAvailable(DOCTOR, MONDAY, LocalTime.of(11, 30))).doesNotThrowAnyException();
        assertThat(service.freeSlots(DOCTOR, MONDAY)).containsExactly(
                LocalTime.of(10, 0), LocalTime.of(10, 30), LocalTime.of(11, 0), LocalTime.of(11, 30));
    }

    @Test
    void rejectsTimesOutsideWorkingHoursAndDaysOff() {
        expect(HttpStatus.CONFLICT, MONDAY, 9, 30);
        expect(HttpStatus.CONFLICT, MONDAY, 12, 0);
        expect(HttpStatus.CONFLICT, MONDAY.plusDays(1), 10, 0);
        assertThat(service.freeSlots(DOCTOR, MONDAY.plusDays(1))).isEmpty();
    }

    @Test
    void rejectsPastAndMisalignedTimes() {
        expect(HttpStatus.BAD_REQUEST, MONDAY.minusWeeks(3), 10, 0);
        expect(HttpStatus.BAD_REQUEST, MONDAY, 10, 15);
        assertThat(service.freeSlots(DOCTOR, MONDAY.minusWeeks(3))).isEmpty();
    }

    @Test
    void approvedLeaveBlocksItsFirstAndLastDay() {
        LeaveRequest leave = new LeaveRequest();
        when(leaveRequests.findByDoctorIdAndStatus(DOCTOR, LeaveStatus.APPROVED)).thenReturn(List.of(leave));

        leave.setStartDate(MONDAY);
        leave.setEndDate(MONDAY.plusDays(1));
        expect(HttpStatus.CONFLICT, MONDAY, 10, 0);
        assertThat(service.freeSlots(DOCTOR, MONDAY)).isEmpty();

        leave.setStartDate(MONDAY.minusDays(1));
        leave.setEndDate(MONDAY);
        expect(HttpStatus.CONFLICT, MONDAY, 10, 0);

        leave.setEndDate(MONDAY.minusDays(1));
        assertThat(service.freeSlots(DOCTOR, MONDAY)).hasSize(4);
    }

    @Test
    void bookedSlotIsTakenButCancelledSlotIsFree() {
        appointmentAt(11, AppointmentStatus.BOOKED);
        expect(HttpStatus.CONFLICT, MONDAY, 11, 0);
        assertThat(service.freeSlots(DOCTOR, MONDAY)).hasSize(3).doesNotContain(LocalTime.of(11, 0));

        appointmentAt(11, AppointmentStatus.CANCELLED);
        assertThatCode(() -> service.requireAvailable(DOCTOR, MONDAY, LocalTime.of(11, 0))).doesNotThrowAnyException();
    }

    @Test
    void inactiveOrUnknownDoctorIsNotFound() {
        doctor.getUser().setActive(false);
        expect(HttpStatus.NOT_FOUND, MONDAY, 10, 0);
        assertThatThrownBy(() -> service.freeSlots(99L, MONDAY)).hasMessageContaining("Doctor not found");
    }
}
