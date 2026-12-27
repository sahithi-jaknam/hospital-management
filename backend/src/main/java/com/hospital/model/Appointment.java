package com.hospital.model;

import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDate;
import java.time.LocalTime;

/** One 30-minute slot with a doctor. */
@Entity
@Getter
@Setter
public class Appointment {

    public static final int SLOT_MINUTES = 30;

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(optional = false)
    private User patient;

    @ManyToOne(optional = false)
    private Doctor doctor;

    /** Null for a plain consultation. */
    @ManyToOne
    private Treatment treatment;

    @Column(name = "appointment_date", nullable = false)
    private LocalDate date;

    @Column(nullable = false)
    private LocalTime startTime;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private AppointmentStatus status = AppointmentStatus.BOOKED;

    private String reason;

    /**
     * Database guard against double booking: unique per doctor, date and time,
     * and null when cancelled so the slot becomes free again.
     */
    @Column(unique = true)
    @Setter(AccessLevel.NONE)
    private String slotKey;

    @PrePersist
    @PreUpdate
    void updateSlotKey() {
        slotKey = status == AppointmentStatus.CANCELLED
                ? null
                : doctor.getId() + "|" + date + "|" + startTime;
    }
}
