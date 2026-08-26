package com.hospital.optimizer.entity;

import jakarta.persistence.*;
import lombok.*;
import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Table(name = "recommendation_history",
       indexes = {
           @Index(name = "idx_rh_user",    columnList = "user_id"),
           @Index(name = "idx_rh_patient", columnList = "patient_details_id"),
           @Index(name = "idx_rh_created", columnList = "created_at")
       })
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class RecommendationHistory {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id", nullable = false)
    @ToString.Exclude
    private User user;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "patient_details_id")
    @ToString.Exclude
    private PatientDetails patientDetails;

    @ManyToOne(fetch = FetchType.EAGER)
    @JoinColumn(name = "hospital_id", nullable = false)
    private Hospital hospital;

    @Column(name = "overall_score")
    private Double overallScore;

    @Column(name = "success_score")
    private Double successScore;

    @Column(name = "cost_score")
    private Double costScore;

    @Column(name = "quality_score")
    private Double qualityScore;

    @Column(name = "insurance_score")
    private Double insuranceScore;

    @Column(name = "recommendation_rank", nullable = false)
    private Integer rank;

    @Column(name = "treatment_name", length = 100)
    private String treatmentName;

    @Column(name = "estimated_cost", precision = 12, scale = 2)
    private BigDecimal estimatedCost;

    @Column(name = "created_at")
    @Builder.Default
    private LocalDateTime createdAt = LocalDateTime.now();
}
