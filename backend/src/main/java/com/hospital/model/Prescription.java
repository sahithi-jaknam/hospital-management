package com.hospital.model;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDateTime;

/** At most one per appointment. Patient and doctor come from the appointment. */
@Entity
@Getter
@Setter
public class Prescription {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @OneToOne(optional = false)
    @JoinColumn(unique = true)
    private Appointment appointment;

    @Column(nullable = false)
    private String diagnosis;

    /** One medicine per line: name, dose, how often, how long. */
    @Column(nullable = false, length = 2000)
    private String medicines;

    @Column(length = 2000)
    private String notes;

    @Column(nullable = false)
    private LocalDateTime createdAt = LocalDateTime.now();
}
