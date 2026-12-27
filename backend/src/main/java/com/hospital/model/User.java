package com.hospital.model;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDate;

/** A login account. Patients are plain users; doctors also have a {@link Doctor} profile. */
@Entity
@Table(name = "users")
@Getter
@Setter
public class User {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String fullName;

    /** Always stored in lower case. */
    @Column(nullable = false, unique = true)
    private String email;

    @Column(nullable = false)
    private String passwordHash;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private Role role;

    private String phone;

    private LocalDate dateOfBirth;

    /** Inactive users cannot log in, and their existing tokens stop working. */
    @Column(nullable = false)
    private boolean active = true;
}
