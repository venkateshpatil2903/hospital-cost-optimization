package com.hospital.optimizer.service;

import com.hospital.optimizer.dto.PatientRequestDTO;
import com.hospital.optimizer.dto.RecommendationResponseDTO;
import com.hospital.optimizer.entity.RecommendationHistory;

import java.util.List;

public interface RecommendationService {
    RecommendationResponseDTO recommend(PatientRequestDTO request, String username);
    List<RecommendationHistory> getUserHistory(String username);
    List<RecommendationHistory> getSessionHistory(Long patientDetailsId);
    long countByUser(String username);
}
