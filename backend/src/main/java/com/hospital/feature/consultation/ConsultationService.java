package com.hospital.feature.consultation;

import com.hospital.feature.consultation.ConsultationDtos.*;
import com.hospital.model.Appointment;
import com.hospital.model.AppointmentStatus;
import com.hospital.model.Doctor;
import com.hospital.model.Prescription;
import com.hospital.model.User;
import com.hospital.repository.AppointmentRepository;
import com.hospital.repository.DoctorRepository;
import com.hospital.repository.PrescriptionRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class ConsultationService {

    private final DoctorRepository doctors;
    private final AppointmentRepository appointments;
    private final PrescriptionRepository prescriptions;

    @Transactional(readOnly = true)
    public List<AppointmentResponse> today(User user) {
        return appointments.findByDoctorIdAndDateOrderByStartTime(doctorOf(user).getId(), LocalDate.now()).stream()
                .map(AppointmentResponse::from).toList();
    }

    @Transactional(readOnly = true)
    public List<AppointmentResponse> past(User user) {
        LocalDate today = LocalDate.now();
        return appointments.findByDoctorIdOrderByDateDescStartTimeDesc(doctorOf(user).getId()).stream()
                .filter(a -> a.getDate().isBefore(today))
                .map(AppointmentResponse::from).toList();
    }

    /** Includes visits to other doctors. A cancelled appointment alone gives no access. */
    @Transactional(readOnly = true)
    public PatientHistory history(User user, Long patientId) {
        Long doctorId = doctorOf(user).getId();
        List<Appointment> all = appointments.findByPatientIdOrderByDateDescStartTimeDesc(patientId);
        User patient = all.stream()
                .filter(a -> a.getDoctor().getId().equals(doctorId))
                .filter(a -> a.getStatus() != AppointmentStatus.CANCELLED)
                .findFirst().map(Appointment::getPatient)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Patient not found"));

        Map<Long, Prescription> byAppointment = prescriptions
                .findByAppointmentPatientIdOrderByCreatedAtDesc(patientId).stream()
                .collect(Collectors.toMap(p -> p.getAppointment().getId(), Function.identity()));
        List<Visit> visits = all.stream()
                .filter(a -> a.getStatus() == AppointmentStatus.COMPLETED)
                .map(a -> Visit.from(a, byAppointment.get(a.getId()))).toList();
        return new PatientHistory(patient.getId(), patient.getFullName(), patient.getDateOfBirth(), visits);
    }

    /** If two requests arrive together, the unique appointment column on Prescription refuses the second. */
    @Transactional
    public Visit prescribe(User user, Long appointmentId, NewPrescription request) {
        Long doctorId = doctorOf(user).getId();
        Appointment appointment = appointments.findById(appointmentId)
                .filter(a -> a.getDoctor().getId().equals(doctorId))
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Appointment not found"));
        if (appointment.getStatus() == AppointmentStatus.COMPLETED) {
            throw conflict("This appointment is already completed");
        }
        if (appointment.getStatus() == AppointmentStatus.CANCELLED) {
            throw conflict("This appointment was cancelled");
        }
        if (appointment.getDate().isAfter(LocalDate.now())) {
            throw conflict("You can write the prescription on the day of the appointment");
        }

        Prescription prescription = new Prescription();
        prescription.setAppointment(appointment);
        prescription.setDiagnosis(request.diagnosis().trim());
        prescription.setMedicines(request.medicines().trim());
        prescription.setNotes(request.notes() == null || request.notes().isBlank() ? null : request.notes().trim());
        prescriptions.save(prescription);
        appointment.setStatus(AppointmentStatus.COMPLETED);
        return Visit.from(appointment, prescription);
    }

    private Doctor doctorOf(User user) {
        return doctors.findByUserId(user.getId()).orElseThrow(
                () -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Doctor profile not found"));
    }

    private ResponseStatusException conflict(String message) {
        return new ResponseStatusException(HttpStatus.CONFLICT, message);
    }
}
