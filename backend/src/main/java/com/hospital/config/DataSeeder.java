package com.hospital.config;

import com.hospital.model.*;
import com.hospital.repository.*;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/** Sample data for the demo. All dates are relative to today, so it never looks stale. */
@Component
@RequiredArgsConstructor
public class DataSeeder implements CommandLineRunner {

    private final UserRepository users;
    private final DoctorRepository doctors;
    private final TreatmentRepository treatments;
    private final AppointmentRepository appointments;
    private final WorkingHoursRepository workingHours;
    private final LeaveRequestRepository leaveRequests;
    private final PrescriptionRepository prescriptions;
    private final PaymentRepository payments;
    private final PasswordEncoder passwordEncoder;

    /** Diagnosis, medicines and notes used for completed visits, by department. */
    private static final Map<String, String[]> CASES = Map.of(
            "Cardiology", new String[]{"Stage 1 hypertension",
                    "Amlodipine 5 mg - once daily - 30 days", "Reduce salt. Record blood pressure every morning."},
            "Orthopedics", new String[]{"Mild knee osteoarthritis",
                    "Paracetamol 650 mg - twice daily after food - 5 days\nCalcium with vitamin D3 - once daily - 60 days",
                    "Avoid stairs where possible. Start physiotherapy."},
            "Dermatology", new String[]{"Contact dermatitis",
                    "Hydrocortisone 1% cream - thin layer twice daily - 7 days\nCetirizine 10 mg - at night - 7 days",
                    "Switch to a fragrance-free soap."},
            "Pediatrics", new String[]{"Seasonal allergic rhinitis",
                    "Saline nasal spray - three times daily - 10 days", "Return if fever develops."},
            "Neurology", new String[]{"Migraine without aura",
                    "Naproxen 250 mg - at onset, up to twice daily - 10 tablets",
                    "Keep a headache diary. Sleep at regular hours."});

    @Override
    @Transactional
    public void run(String... args) {
        if (users.count() > 0) {
            return;
        }
        String patientHash = passwordEncoder.encode("Patient@123");
        String doctorHash = passwordEncoder.encode("Doctor@123");

        user("Meera Nair", "admin@hospital.com", passwordEncoder.encode("Admin@123"), Role.ADMIN, 1982);

        User asha = user("Asha Verma", "patient@hospital.com", patientHash, Role.PATIENT, 1991);
        User rohan = user("Rohan Gupta", "rohan.gupta@example.com", patientHash, Role.PATIENT, 1978);
        User fatima = user("Fatima Khan", "fatima.khan@example.com", patientHash, Role.PATIENT, 1986);
        User daniel = user("Daniel Thomas", "daniel.thomas@example.com", patientHash, Role.PATIENT, 1965);
        User kavya = user("Kavya Reddy", "kavya.reddy@example.com", patientHash, Role.PATIENT, 2001);
        List<User> patients = List.of(asha, rohan, fatima, daniel, kavya);

        Doctor arjun = doctor("Dr. Arjun Mehta", "doctor@hospital.com", doctorHash, "Cardiology",
                "Interventional Cardiologist", "MD, DM Cardiology", 14, 900,
                "Treats high blood pressure, chest pain and heart rhythm problems.");
        Doctor priya = doctor("Dr. Priya Iyer", "priya.iyer@hospital.com", doctorHash, "Dermatology",
                "Dermatologist", "MD Dermatology", 9, 700, "Focuses on eczema, acne and skin allergies.");
        Doctor samuel = doctor("Dr. Samuel D'Souza", "samuel.dsouza@hospital.com", doctorHash, "Orthopedics",
                "Joint Replacement Surgeon", "MS Orthopedics", 18, 850, "Knee and hip specialist with a focus on early recovery.");
        Doctor neha = doctor("Dr. Neha Kulkarni", "neha.kulkarni@hospital.com", doctorHash, "Pediatrics",
                "Pediatrician", "MD Pediatrics", 11, 600, "Cares for newborns, children and teenagers.");
        Doctor imran = doctor("Dr. Imran Sheikh", "imran.sheikh@hospital.com", doctorHash, "Neurology",
                "Neurologist", "MD, DM Neurology", 16, 1000, "Treats migraine, epilepsy and nerve pain.");
        Doctor lakshmi = doctor("Dr. Lakshmi Rao", "lakshmi.rao@hospital.com", doctorHash, "Cardiology",
                "Heart Failure Specialist", "MD, DNB Cardiology", 7, 800, "Long-term care for heart failure and valve disease.");
        List<Doctor> allDoctors = List.of(arjun, priya, samuel, neha, imran, lakshmi);

        treatment("Echocardiogram", "Cardiology", "Ultrasound scan of the heart's chambers and valves.", 2200);
        treatment("ECG", "Cardiology", "Quick recording of the heart's electrical activity.", 500);
        treatment("Skin Allergy Test", "Dermatology", "Patch test for common skin allergens.", 1500);
        treatment("Acne Treatment Session", "Dermatology", "In-clinic peel with a home care plan.", 1800);
        treatment("Knee Physiotherapy", "Orthopedics", "Guided session to restore strength and movement.", 900);
        treatment("Fracture Cast", "Orthopedics", "Casting and follow-up advice for simple fractures.", 2500);
        treatment("Child Vaccination", "Pediatrics", "Age-based vaccines with a growth check.", 1200);
        treatment("EEG", "Neurology", "Recording of brain activity to look for seizures.", 2800);
        Map<String, Treatment> firstTreatment = treatments.findAll().stream()
                .collect(Collectors.toMap(Treatment::getDepartment, t -> t, (first, second) -> first));

        // Every day for Dr. Mehta, so the demo doctor always has appointments today
        for (DayOfWeek day : DayOfWeek.values()) {
            hours(arjun, day, 9, 17);
        }
        for (Doctor doctor : allDoctors.subList(1, allDoctors.size())) {
            for (DayOfWeek day : DayOfWeek.values()) {
                if (day == DayOfWeek.SATURDAY) {
                    hours(doctor, day, 10, 13);
                } else if (day != DayOfWeek.SUNDAY) {
                    hours(doctor, day, 10, 18);
                }
            }
        }

        LocalDate today = LocalDate.now();
        // Six months of completed visits: more recent months are busier
        for (int month = 5; month >= 0; month--) {
            for (int i = 0; i < 9 - month; i++) {
                Doctor doctor = allDoctors.get((i + month) % allDoctors.size());
                LocalDate date = workday(doctor, today.minusDays(month * 30L + 2 + i * 2L), -1);
                completed(patients.get((i * 2 + month) % patients.size()), doctor,
                        i % 3 == 0 ? firstTreatment.get(doctor.getDepartment()) : null,
                        date, LocalTime.of(10 + month % 3, i % 2 * 30));
            }
        }

        completed(daniel, arjun, null, today, LocalTime.of(9, 0));
        booked(asha, arjun, firstTreatment.get("Cardiology"), today, LocalTime.of(11, 0), "Follow-up on blood pressure");
        booked(rohan, arjun, null, today, LocalTime.of(14, 30), "Chest tightness after exercise");
        booked(kavya, arjun, null, today, LocalTime.of(16, 0), "Palpitations");
        booked(asha, priya, null, workday(priya, today.plusDays(3), 1), LocalTime.of(10, 30), "Rash on both arms");
        booked(fatima, samuel, firstTreatment.get("Orthopedics"), workday(samuel, today.plusDays(2), 1),
                LocalTime.of(11, 0), "Knee pain");
        booked(daniel, imran, null, workday(imran, today.plusDays(4), 1), LocalTime.of(12, 0), "Frequent headaches");
        booked(kavya, neha, null, workday(neha, today.plusDays(5), 1), LocalTime.of(10, 0), "Vaccination advice");

        Appointment cancelled = appointment(rohan, priya, null, workday(priya, today.plusDays(1), 1),
                LocalTime.of(12, 0), "Mole check");
        cancelled.setStatus(AppointmentStatus.CANCELLED);
        appointments.save(cancelled);

        leave(arjun, today.plusDays(10), 1, "Medical conference", LeaveStatus.PENDING);
        leave(samuel, today.plusDays(7), 2, "Family function", LeaveStatus.PENDING);
        leave(imran, today.plusDays(14), 1, "Personal work", LeaveStatus.APPROVED);
        leave(neha, today.minusDays(20), 3, "Vacation", LeaveStatus.REJECTED);
    }

    private User user(String name, String email, String hash, Role role, int birthYear) {
        User user = new User();
        user.setFullName(name);
        user.setEmail(email);
        user.setPasswordHash(hash);
        user.setRole(role);
        user.setPhone("+91 90000 " + (10000 + users.count()));
        user.setDateOfBirth(LocalDate.of(birthYear, 4, 12));
        return users.save(user);
    }

    private Doctor doctor(String name, String email, String hash, String department, String specialization,
                          String qualification, int experienceYears, int fee, String bio) {
        Doctor doctor = new Doctor();
        doctor.setUser(user(name, email, hash, Role.DOCTOR, 2000 - experienceYears));
        doctor.setDepartment(department);
        doctor.setSpecialization(specialization);
        doctor.setQualification(qualification);
        doctor.setExperienceYears(experienceYears);
        doctor.setConsultationFee(BigDecimal.valueOf(fee));
        doctor.setBio(bio);
        return doctors.save(doctor);
    }

    private void treatment(String name, String department, String description, int price) {
        Treatment treatment = new Treatment();
        treatment.setName(name);
        treatment.setDepartment(department);
        treatment.setDescription(description);
        treatment.setPrice(BigDecimal.valueOf(price));
        treatments.save(treatment);
    }

    private void hours(Doctor doctor, DayOfWeek day, int from, int to) {
        WorkingHours hours = new WorkingHours();
        hours.setDoctor(doctor);
        hours.setDayOfWeek(day);
        hours.setStartTime(LocalTime.of(from, 0));
        hours.setEndTime(LocalTime.of(to, 0));
        workingHours.save(hours);
    }

    /** The nearest day the doctor works, starting at date and moving by step days. */
    private LocalDate workday(Doctor doctor, LocalDate date, int step) {
        while (workingHours.findByDoctorIdAndDayOfWeek(doctor.getId(), date.getDayOfWeek()).isEmpty()) {
            date = date.plusDays(step);
        }
        return date;
    }

    private Appointment appointment(User patient, Doctor doctor, Treatment treatment,
                                    LocalDate date, LocalTime time, String reason) {
        Appointment appointment = new Appointment();
        appointment.setPatient(patient);
        appointment.setDoctor(doctor);
        appointment.setTreatment(treatment);
        appointment.setDate(date);
        appointment.setStartTime(time);
        appointment.setReason(reason);
        return appointment;
    }

    private void booked(User patient, Doctor doctor, Treatment treatment,
                        LocalDate date, LocalTime time, String reason) {
        payments.save(payment(appointments.save(appointment(patient, doctor, treatment, date, time, reason))));
    }

    private void completed(User patient, Doctor doctor, Treatment treatment, LocalDate date, LocalTime time) {
        // Skip a slot that is already taken
        if (appointments.existsByDoctorIdAndDateAndStartTimeAndStatusNot(
                doctor.getId(), date, time, AppointmentStatus.CANCELLED)) {
            return;
        }
        String[] visit = CASES.get(doctor.getDepartment());
        Appointment appointment = appointment(patient, doctor, treatment, date, time, "Consultation");
        appointment.setStatus(AppointmentStatus.COMPLETED);
        appointments.save(appointment);

        Prescription prescription = new Prescription();
        prescription.setAppointment(appointment);
        prescription.setDiagnosis(visit[0]);
        prescription.setMedicines(visit[1]);
        prescription.setNotes(visit[2]);
        prescription.setCreatedAt(date.atTime(time).plusMinutes(Appointment.SLOT_MINUTES));
        prescriptions.save(prescription);

        Payment payment = payment(appointment);
        payment.setStatus(PaymentStatus.PAID);
        payment.setMethod(appointment.getId() % 2 == 0 ? PaymentMethod.CARD : PaymentMethod.UPI);
        payment.setTransactionRef("MOCK-" + (100000 + appointment.getId()));
        payment.setPaidAt(date.atTime(time));
        payments.save(payment);
    }

    private Payment payment(Appointment appointment) {
        Payment payment = new Payment();
        payment.setAppointment(appointment);
        payment.setAmount(appointment.getTreatment() != null
                ? appointment.getTreatment().getPrice()
                : appointment.getDoctor().getConsultationFee());
        return payment;
    }

    private void leave(Doctor doctor, LocalDate start, int days, String reason, LeaveStatus status) {
        LeaveRequest leave = new LeaveRequest();
        leave.setDoctor(doctor);
        leave.setStartDate(start);
        leave.setEndDate(start.plusDays(days - 1));
        leave.setReason(reason);
        leave.setStatus(status);
        leaveRequests.save(leave);
    }
}
