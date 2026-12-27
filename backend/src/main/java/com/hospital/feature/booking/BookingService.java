package com.hospital.feature.booking;

import com.hospital.feature.booking.BookingDtos.*;
import com.hospital.model.*;
import com.hospital.repository.AppointmentRepository;
import com.hospital.repository.DoctorRepository;
import com.hospital.repository.PaymentRepository;
import com.hospital.repository.TreatmentRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;

@Service
@RequiredArgsConstructor
public class BookingService {

    private final DoctorRepository doctors;
    private final TreatmentRepository treatments;
    private final AppointmentRepository appointments;
    private final PaymentRepository payments;
    private final AvailabilityService availability;

    public List<DoctorResponse> findDoctors(String search, String department) {
        return doctors.findByUserActiveTrue().stream()
                .filter(d -> contains(d.getUser().getFullName(), search) || contains(d.getSpecialization(), search))
                .filter(d -> department.isBlank() || d.getDepartment().equals(department))
                .map(DoctorResponse::from)
                .sorted(Comparator.comparing(DoctorResponse::fullName))
                .toList();
    }

    public List<TreatmentResponse> findTreatments(String search, String department) {
        return treatments.findAll().stream()
                .filter(t -> contains(t.getName(), search) || contains(t.getDescription(), search))
                .filter(t -> department.isBlank() || t.getDepartment().equals(department))
                .map(TreatmentResponse::from)
                .sorted(Comparator.comparing(TreatmentResponse::name))
                .toList();
    }

    @Transactional
    public BookingResponse book(User patient, BookingRequest request) {
        Doctor doctor = availability.requireActiveDoctor(request.doctorId());
        Treatment treatment = findTreatment(request.treatmentId(), doctor);
        availability.requireAvailable(doctor.getId(), request.date(), request.startTime());
        requirePatientIsFree(patient, request.date(), request.startTime());

        Appointment appointment = new Appointment();
        appointment.setPatient(patient);
        appointment.setDoctor(doctor);
        appointment.setTreatment(treatment);
        appointment.setDate(request.date());
        appointment.setStartTime(request.startTime());
        appointment.setReason(request.reason().trim());
        try {
            appointments.saveAndFlush(appointment);
        } catch (DataIntegrityViolationException e) {
            // Someone else took the slot after the check above; the unique slotKey caught it
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "This time was just booked. Please choose another one.");
        }

        Payment payment = new Payment();
        payment.setAppointment(appointment);
        payment.setAmount(treatment != null ? treatment.getPrice() : doctor.getConsultationFee());
        return BookingResponse.from(appointment, payments.save(payment));
    }

    private Treatment findTreatment(Long treatmentId, Doctor doctor) {
        if (treatmentId == null) {
            return null;
        }
        Treatment treatment = treatments.findById(treatmentId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Treatment not found"));
        if (!treatment.getDepartment().equals(doctor.getDepartment())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "This doctor does not offer this treatment");
        }
        return treatment;
    }

    private void requirePatientIsFree(User patient, LocalDate date, LocalTime startTime) {
        boolean busy = appointments.findByPatientIdOrderByDateDescStartTimeDesc(patient.getId()).stream()
                .anyMatch(a -> a.getStatus() == AppointmentStatus.BOOKED
                        && a.getDate().equals(date) && a.getStartTime().equals(startTime));
        if (busy) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "You already have another appointment at this time");
        }
    }

    private boolean contains(String text, String search) {
        return text != null && text.toLowerCase(Locale.ROOT).contains(search.trim().toLowerCase(Locale.ROOT));
    }
}
