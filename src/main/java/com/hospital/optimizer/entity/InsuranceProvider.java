package com.hospital.optimizer.entity;

import jakarta.persistence.*;
import lombok.*;

@Entity
@Table(name = "insurance_providers")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class InsuranceProvider {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "hospital_id", nullable = false)
    @ToString.Exclude
    private Hospital hospital;

    @Column(name = "provider_name", nullable = false, length = 100)
    private String providerName;

    @Column(name = "coverage_percent")
    private Double coveragePercent;

    @Column(name = "is_active")
    @Builder.Default
    private Boolean isActive = true;
}
