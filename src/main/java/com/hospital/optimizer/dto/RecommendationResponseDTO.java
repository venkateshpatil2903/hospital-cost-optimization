package com.hospital.optimizer.dto;

import lombok.*;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class RecommendationResponseDTO {

    private PatientRequestDTO      patientQuery;
    private List<HospitalScoreDTO> topHospitals;

    private BigDecimal minCost;
    private BigDecimal maxCost;
    private BigDecimal avgCost;
    private Double     avgSuccessRate;
    private String     bestValueHospital;
    private String     highestSuccessHospital;

    private LocalDateTime generatedAt;
    private Long          sessionId;
}
