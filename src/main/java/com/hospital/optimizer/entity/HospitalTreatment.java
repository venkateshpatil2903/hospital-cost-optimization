package com.hospital.optimizer.entity;

import jakarta.persistence.*;
import lombok.*;
import java.math.BigDecimal;

@Entity
@Table(name = "hospital_treatments")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class HospitalTreatment {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.EAGER)
    @JoinColumn(name = "hospital_id", nullable = false)
    private Hospital hospital;

    @ManyToOne(fetch = FetchType.EAGER)
    @JoinColumn(name = "treatment_id", nullable = false)
    private Treatment treatment;

    @Column(nullable = false, precision = 12, scale = 2)
    private BigDecimal cost;

    @Column(name = "success_rate", nullable = false)
    private Double successRate;

    @Column(name = "avg_duration_days")
    private Integer avgDurationDays;

    @Column(name = "available_slots")
    private Integer availableSlots;
}
