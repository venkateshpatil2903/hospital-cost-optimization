package com.hospital.optimizer.dto;

import lombok.*;
import java.math.BigDecimal;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class HospitalScoreDTO implements Comparable<HospitalScoreDTO> {

    private Long   hospitalId;
    private String hospitalName;
    private String city;
    private Double qualityRating;

    private String     treatmentName;
    private BigDecimal treatmentCost;
    private Double     successRate;
    private Integer    avgDurationDays;

    private String insuranceProvider;
    private Double insuranceCoveragePercent;

    // Sub-scores (0–100 each, normalized)
    private Double successScore;
    private Double costScore;
    private Double qualityScore;
    private Double insuranceScore;

    // Weighted overall: 40%S + 30%C + 20%Q + 10%I
    private Double overallScore;

    private Integer    rank;
    private boolean    withinBudget;
    private BigDecimal estimatedOutOfPocket;

    @Override
    public int compareTo(HospitalScoreDTO other) {
        return Double.compare(other.overallScore, this.overallScore); // descending
    }
}
