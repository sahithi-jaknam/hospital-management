package com.hospital.model;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;

/** A service offered by a department; any doctor of that department can perform it. */
@Entity
@Getter
@Setter
public class Treatment {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String name;

    @Column(nullable = false)
    private String department;

    @Column(length = 1000)
    private String description;

    @Column(nullable = false)
    private BigDecimal price;
}
