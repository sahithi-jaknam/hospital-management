package com.hospital.feature.management;

import com.hospital.feature.management.ManagementAppointmentRepository.DepartmentRevenue;
import com.hospital.feature.management.ManagementAppointmentRepository.DoctorCount;
import com.hospital.feature.management.ManagementDtos.*;
import com.hospital.model.AppointmentStatus;
import com.hospital.model.Doctor;
import com.hospital.model.PaymentStatus;
import com.hospital.model.Role;
import com.hospital.model.Treatment;
import com.hospital.model.User;
import com.hospital.repository.DoctorRepository;
import com.hospital.repository.TreatmentRepository;
import com.hospital.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.TreeMap;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/** Doctors are never deleted, because past visits refer to them. They are deactivated instead. */
@Service
@RequiredArgsConstructor
public class ManagementService {

    /** Stand-ins for "no start date" and "no end date". */
    private static final LocalDate EARLIEST = LocalDate.of(1900, 1, 1);
    private static final LocalDate LATEST = LocalDate.of(9999, 12, 31);

    private final DoctorRepository doctors;
    private final UserRepository users;
    private final TreatmentRepository treatments;
    private final ManagementAppointmentRepository appointments;
    private final PasswordEncoder passwordEncoder;

    @Transactional(readOnly = true)
    public List<DoctorResponse> doctors() {
        Map<Long, Long> upcoming = upcomingByDoctor();
        return doctors.findAll().stream()
                .map(d -> DoctorResponse.from(d, upcoming.getOrDefault(d.getId(), 0L)))
                .sorted(Comparator.comparing(DoctorResponse::fullName, String.CASE_INSENSITIVE_ORDER))
                .toList();
    }

    @Transactional
    public DoctorResponse create(DoctorRequest request) {
        String email = request.email().trim().toLowerCase(Locale.ROOT);
        if (users.existsByEmail(email)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "An account with this email already exists");
        }
        User user = new User();
        user.setEmail(email);
        user.setPasswordHash(passwordEncoder.encode(request.password()));
        user.setRole(Role.DOCTOR);
        Doctor doctor = new Doctor();
        doctor.setUser(user);
        applyProfile(doctor, request);
        users.save(user);
        return DoctorResponse.from(doctors.save(doctor), 0);
    }

    @Transactional
    public DoctorResponse update(Long id, DoctorRequest request) {
        Doctor doctor = find(id);
        applyProfile(doctor, request);
        return respond(doctor);
    }

    @Transactional
    public DoctorResponse setActive(Long id, boolean active) {
        Doctor doctor = find(id);
        doctor.getUser().setActive(active);
        return respond(doctor);
    }

    @Transactional(readOnly = true)
    public List<DepartmentSummary> departments() {
        List<Doctor> all = doctors.findAll();
        Map<Long, Long> visits = countByDoctor(AppointmentStatus.COMPLETED, EARLIEST, LATEST);
        Map<String, BigDecimal> revenue = appointments.revenueByDepartment(PaymentStatus.PAID).stream()
                .collect(Collectors.toMap(DepartmentRevenue::getDepartment, DepartmentRevenue::getTotal));

        Map<String, List<Doctor>> byDepartment = all.stream()
                .collect(Collectors.groupingBy(Doctor::getDepartment, TreeMap::new, Collectors.toList()));
        return byDepartment.entrySet().stream()
                .map(entry -> new DepartmentSummary(entry.getKey(),
                        entry.getValue().stream().filter(d -> d.getUser().isActive()).count(),
                        entry.getValue().stream().mapToLong(d -> visits.getOrDefault(d.getId(), 0L)).sum(),
                        revenue.getOrDefault(entry.getKey(), BigDecimal.ZERO)))
                .toList();
    }

    /** Busiest first. Doctors with no visits are listed too, unless they are inactive. */
    @Transactional(readOnly = true)
    public List<DoctorVisits> doctorVisits(LocalDate from, LocalDate to) {
        LocalDate start = from != null ? from : EARLIEST;
        LocalDate end = to != null ? to : LATEST;
        if (start.isAfter(end)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "The start date must not be after the end date");
        }
        Map<Long, Long> visits = countByDoctor(AppointmentStatus.COMPLETED, start, end);
        return doctors.findAll().stream()
                .map(d -> new DoctorVisits(d.getId(), d.getUser().getFullName(), d.getDepartment(),
                        d.getUser().isActive(), visits.getOrDefault(d.getId(), 0L)))
                .filter(v -> v.active() || v.completedVisits() > 0)
                .sorted(Comparator.comparingLong(DoctorVisits::completedVisits).reversed()
                        .thenComparing(DoctorVisits::fullName, String.CASE_INSENSITIVE_ORDER))
                .toList();
    }

    private Doctor find(Long id) {
        return doctors.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Doctor not found"));
    }

    private DoctorResponse respond(Doctor doctor) {
        return DoctorResponse.from(doctor, upcomingByDoctor().getOrDefault(doctor.getId(), 0L));
    }

    private Map<Long, Long> upcomingByDoctor() {
        return countByDoctor(AppointmentStatus.BOOKED, LocalDate.now(), LATEST);
    }

    private Map<Long, Long> countByDoctor(AppointmentStatus status, LocalDate from, LocalDate to) {
        return appointments.countByDoctor(status, from, to).stream()
                .collect(Collectors.toMap(DoctorCount::getDoctorId, DoctorCount::getTotal));
    }

    private void applyProfile(Doctor doctor, DoctorRequest request) {
        // Look this up before changing the doctor, so its own old spelling still counts as existing
        String department = existingSpelling(request.department().trim());
        doctor.getUser().setFullName(request.fullName().trim());
        doctor.getUser().setPhone(request.phone().trim());
        doctor.setDepartment(department);
        doctor.setSpecialization(request.specialization().trim());
        doctor.setQualification(trimToNull(request.qualification()));
        doctor.setExperienceYears(request.experienceYears());
        doctor.setConsultationFee(request.consultationFee());
        doctor.setBio(trimToNull(request.bio()));
    }

    /**
     * Departments are plain text and must match exactly for treatments and dashboards,
     * so "cardiology" becomes the "Cardiology" already in use.
     */
    private String existingSpelling(String department) {
        return Stream.concat(
                        treatments.findAll().stream().map(Treatment::getDepartment),
                        doctors.findAll().stream().map(Doctor::getDepartment))
                .filter(department::equalsIgnoreCase)
                .findFirst().orElse(department);
    }

    private String trimToNull(String text) {
        return text == null || text.isBlank() ? null : text.trim();
    }
}
