package com.hospital.config;

import com.hospital.model.Appointment;
import com.hospital.model.AppointmentStatus;
import com.hospital.model.WorkingHours;
import com.hospital.repository.*;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.transaction.annotation.Transactional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@SpringBootTest
@Transactional
class SampleDataTests {

    @Autowired
    AppointmentRepository appointments;
    @Autowired
    WorkingHoursRepository workingHours;
    @Autowired
    TreatmentRepository treatments;
    @Autowired
    PrescriptionRepository prescriptions;
    @Autowired
    PaymentRepository payments;
    @Autowired
    LeaveRequestRepository leaveRequests;

    @Test
    void everyTableHasDataAndAppointmentsFitWorkingHours() {
        assertThat(treatments.count()).isPositive();
        assertThat(prescriptions.count()).isPositive();
        assertThat(payments.count()).isPositive();
        assertThat(leaveRequests.count()).isPositive();
        assertThat(appointments.findAll()).isNotEmpty().allSatisfy(a -> {
            WorkingHours hours = workingHours
                    .findByDoctorIdAndDayOfWeek(a.getDoctor().getId(), a.getDate().getDayOfWeek()).orElseThrow();
            assertThat(a.getStartTime()).isBetween(hours.getStartTime(),
                    hours.getEndTime().minusMinutes(Appointment.SLOT_MINUTES));
        });
    }

    @Test
    void databaseBlocksDoubleBookingButFreesCancelledSlots() {
        Appointment existing = appointments.findAll().stream()
                .filter(a -> a.getStatus() == AppointmentStatus.BOOKED).findFirst().orElseThrow();

        existing.setStatus(AppointmentStatus.CANCELLED);
        appointments.saveAndFlush(existing);
        appointments.saveAndFlush(copyOf(existing));

        assertThatThrownBy(() -> appointments.saveAndFlush(copyOf(existing)))
                .isInstanceOf(DataIntegrityViolationException.class);
    }

    private Appointment copyOf(Appointment other) {
        Appointment copy = new Appointment();
        copy.setPatient(other.getPatient());
        copy.setDoctor(other.getDoctor());
        copy.setDate(other.getDate());
        copy.setStartTime(other.getStartTime());
        return copy;
    }
}
