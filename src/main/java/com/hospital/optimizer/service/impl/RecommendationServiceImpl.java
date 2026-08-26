package com.hospital.optimizer.service.impl;

import com.hospital.optimizer.algorithm.RecommendationEngine;
import com.hospital.optimizer.dto.*;
import com.hospital.optimizer.entity.*;
import com.hospital.optimizer.repository.*;
import com.hospital.optimizer.service.RecommendationService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.PageRequest;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;

@Service
@Slf4j
@RequiredArgsConstructor
public class RecommendationServiceImpl implements RecommendationService {

    private final HospitalTreatmentRepository htRepo;
    private final RecommendationHistoryRepository historyRepo;
    private final PatientDetailsRepository patientDetailsRepo;
    private final UserRepository userRepo;
    private final HospitalRepository hospitalRepo;
    private final RecommendationEngine engine;

    @Override
    @Transactional
    public RecommendationResponseDTO recommend(PatientRequestDTO request, String username) {
        log.info("Recommendation: user={} treatment={} city={}",
                username, request.getTreatmentType(), request.getCity());

        User user = userRepo.findByUsername(username)
                .orElseThrow(() -> new RuntimeException("User not found: " + username));

        PatientDetails patient = savePatientDetails(request, user);

        List<HospitalTreatment> candidates =
                htRepo.findByTreatmentAndCity(request.getTreatmentType(), request.getCity());

        if (candidates.isEmpty()) {
            log.warn("No city match for {}. Trying national fallback.", request.getCity());
            candidates = htRepo.findByTreatmentName(request.getTreatmentType());
        }

        if (candidates.isEmpty()) {
            return RecommendationResponseDTO.builder()
                    .patientQuery(request)
                    .topHospitals(Collections.emptyList())
                    .generatedAt(LocalDateTime.now())
                    .sessionId(patient.getId())
                    .build();
        }

        List<HospitalScoreDTO> ranked = engine.rank(
                candidates, request.getInsuranceProvider(), request.getBudget());

        RecommendationResponseDTO response = buildResponse(request, ranked, patient.getId());

        saveHistoryAsync(ranked, user, patient);

        return response;
    }

    @Override
    public List<RecommendationHistory> getUserHistory(String username) {
        User user = userRepo.findByUsername(username)
                .orElseThrow(() -> new RuntimeException("User not found: " + username));
        return historyRepo.findByUserIdOrderByCreatedAtDesc(user.getId());
    }

    @Override
    public List<RecommendationHistory> getSessionHistory(Long patientDetailsId) {
        return historyRepo.findByPatientDetailsIdOrderByRank(patientDetailsId);
    }

    @Override
    public long countByUser(String username) {
        return userRepo.findByUsername(username)
                .map(u -> historyRepo.countByUserId(u.getId()))
                .orElse(0L);
    }

    // ── Private helpers ──────────────────────────────────────

    private PatientDetails savePatientDetails(PatientRequestDTO req, User user) {
        return patientDetailsRepo.save(PatientDetails.builder()
                .user(user)
                .fullName(req.getFullName())
                .age(req.getAge())
                .city(req.getCity())
                .treatmentType(req.getTreatmentType())
                .insuranceProvider(req.getInsuranceProvider())
                .budget(req.getBudget())
                .createdAt(LocalDateTime.now())
                .build());
    }

    private RecommendationResponseDTO buildResponse(PatientRequestDTO req,
            List<HospitalScoreDTO> ranked, Long sessionId) {

        if (ranked.isEmpty()) {
            return RecommendationResponseDTO.builder()
                    .patientQuery(req).topHospitals(Collections.emptyList())
                    .generatedAt(LocalDateTime.now()).sessionId(sessionId).build();
        }

        BigDecimal minCost = ranked.stream().map(HospitalScoreDTO::getTreatmentCost)
                .min(Comparator.naturalOrder()).orElse(BigDecimal.ZERO);
        BigDecimal maxCost = ranked.stream().map(HospitalScoreDTO::getTreatmentCost)
                .max(Comparator.naturalOrder()).orElse(BigDecimal.ZERO);
        BigDecimal avgCost = ranked.stream().map(HospitalScoreDTO::getTreatmentCost)
                .reduce(BigDecimal.ZERO, BigDecimal::add)
                .divide(BigDecimal.valueOf(ranked.size()), 2, RoundingMode.HALF_UP);
        double avgSuccess = ranked.stream().mapToDouble(HospitalScoreDTO::getSuccessRate)
                .average().orElse(0);
        String bestValue = ranked.stream()
                .max(Comparator.comparingDouble(HospitalScoreDTO::getCostScore))
                .map(HospitalScoreDTO::getHospitalName).orElse("-");
        String highestSuccess = ranked.stream()
                .max(Comparator.comparingDouble(HospitalScoreDTO::getSuccessRate))
                .map(HospitalScoreDTO::getHospitalName).orElse("-");

        return RecommendationResponseDTO.builder()
                .patientQuery(req).topHospitals(ranked)
                .minCost(minCost).maxCost(maxCost).avgCost(avgCost)
                .avgSuccessRate(Math.round(avgSuccess * 10.0) / 10.0)
                .bestValueHospital(bestValue).highestSuccessHospital(highestSuccess)
                .generatedAt(LocalDateTime.now()).sessionId(sessionId).build();
    }

    @Async
    @Transactional
    public void saveHistoryAsync(List<HospitalScoreDTO> ranked, User user, PatientDetails patient) {
        List<RecommendationHistory> records = ranked.stream()
                .map(dto -> RecommendationHistory.builder()
                        .user(user)
                        .patientDetails(patient)
                        .hospital(hospitalRepo.getReferenceById(dto.getHospitalId()))
                        .overallScore(dto.getOverallScore())
                        .successScore(dto.getSuccessScore())
                        .costScore(dto.getCostScore())
                        .qualityScore(dto.getQualityScore())
                        .insuranceScore(dto.getInsuranceScore())
                        .rank(dto.getRank())
                        .treatmentName(dto.getTreatmentName())
                        .estimatedCost(dto.getTreatmentCost())
                        .createdAt(LocalDateTime.now())
                        .build())
                .collect(Collectors.toList());
        historyRepo.saveAll(records);
        log.debug("Saved {} history records for user={}", records.size(), user.getUsername());
    }
}
