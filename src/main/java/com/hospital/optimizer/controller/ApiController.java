package com.hospital.optimizer.controller;

import com.hospital.optimizer.dto.*;
import com.hospital.optimizer.entity.*;
import com.hospital.optimizer.repository.HospitalTreatmentRepository;
import com.hospital.optimizer.service.*;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.*;
import org.springframework.web.bind.annotation.*;

import java.security.Principal;
import java.util.*;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/v1")
@RequiredArgsConstructor
@Slf4j
public class ApiController {

    private final HospitalService            hospitalService;
    private final RecommendationService      recommendationService;
    private final HospitalTreatmentRepository htRepo;

    // ── Hospitals ─────────────────────────────────────────────
    @GetMapping("/hospitals")
    public ResponseEntity<List<HospitalSummary>> getHospitals(
            @RequestParam(required = false) String city) {
        var list = (city != null && !city.isBlank())
                ? hospitalService.getByCity(city) : hospitalService.getAllActive();
        return ResponseEntity.ok(list.stream().map(HospitalSummary::from).collect(Collectors.toList()));
    }

    @GetMapping("/hospitals/{id}")
    public ResponseEntity<Hospital> getHospital(@PathVariable Long id) {
        return ResponseEntity.ok(hospitalService.getById(id));
    }

    @GetMapping("/hospitals/{id}/treatments")
    public ResponseEntity<List<TreatmentSummary>> getHospitalTreatments(@PathVariable Long id) {
        return ResponseEntity.ok(hospitalService.getTreatments(id).stream()
                .map(TreatmentSummary::from).collect(Collectors.toList()));
    }

    @GetMapping("/hospitals/{id}/insurance")
    public ResponseEntity<List<InsuranceProvider>> getInsurance(@PathVariable Long id) {
        return ResponseEntity.ok(hospitalService.getInsuranceProviders(id));
    }

    @GetMapping("/compare")
    public ResponseEntity<List<Hospital>> compare(@RequestParam List<Long> ids) {
        return ResponseEntity.ok(ids.stream().map(hospitalService::getById).collect(Collectors.toList()));
    }

    // ── Recommendation ────────────────────────────────────────
    @PostMapping("/recommend")
    public ResponseEntity<RecommendationResponseDTO> recommend(
            @Valid @RequestBody PatientRequestDTO req, Principal principal) {
        return ResponseEntity.ok(recommendationService.recommend(req, principal.getName()));
    }

    // ── Reference data ────────────────────────────────────────
    @GetMapping("/cities")
    public ResponseEntity<List<String>> getCities() {
        return ResponseEntity.ok(hospitalService.getAllCities());
    }

    @GetMapping("/treatments")
    public ResponseEntity<List<String>> getTreatments() {
        return ResponseEntity.ok(hospitalService.getAllTreatmentNames());
    }

    @GetMapping("/insurance-providers")
    public ResponseEntity<List<String>> getInsuranceProviders() {
        return ResponseEntity.ok(hospitalService.getAllInsuranceProviders());
    }

    // ── History ───────────────────────────────────────────────
    @GetMapping("/history")
    public ResponseEntity<List<HistorySummary>> getHistory(Principal principal) {
        return ResponseEntity.ok(recommendationService.getUserHistory(principal.getName())
                .stream().map(HistorySummary::from).collect(Collectors.toList()));
    }

    // ── Cost analysis (for chart.js) ──────────────────────────
    @GetMapping("/cost-analysis")
    public ResponseEntity<List<CostAnalysis>> costAnalysis(
            @RequestParam String treatment,
            @RequestParam(required = false) String city) {
        var records = (city != null && !city.isBlank())
                ? htRepo.findByTreatmentAndCity(treatment, city)
                : htRepo.findByTreatmentName(treatment);
        return ResponseEntity.ok(records.stream()
                .map(ht -> new CostAnalysis(
                        ht.getHospital().getName(), ht.getHospital().getCity(),
                        ht.getCost().doubleValue(), ht.getSuccessRate(),
                        ht.getHospital().getQualityRating()))
                .sorted(Comparator.comparingDouble(CostAnalysis::cost))
                .collect(Collectors.toList()));
    }

    // ── Dashboard stats ───────────────────────────────────────
    @GetMapping("/dashboard/stats")
    public ResponseEntity<Map<String, Object>> dashboardStats(Principal principal) {
        long total = recommendationService.countByUser(principal.getName());
        return ResponseEntity.ok(Map.of("totalRecommendations", total));
    }

    // ── Lightweight record projections ────────────────────────
    record HospitalSummary(Long id, String name, String city,
                           Double qualityRating, Boolean isActive, Integer bedCount) {
        static HospitalSummary from(Hospital h) {
            return new HospitalSummary(h.getId(), h.getName(), h.getCity(),
                    h.getQualityRating(), h.getIsActive(), h.getBedCount());
        }
    }

    record TreatmentSummary(Long id, String name, Double cost,
                            Double successRate, Integer avgDays) {
        static TreatmentSummary from(HospitalTreatment ht) {
            return new TreatmentSummary(ht.getId(), ht.getTreatment().getName(),
                    ht.getCost().doubleValue(), ht.getSuccessRate(), ht.getAvgDurationDays());
        }
    }

    record HistorySummary(Long id, String hospitalName, String treatment,
                          Double overallScore, Integer rank, String createdAt) {
        static HistorySummary from(com.hospital.optimizer.entity.RecommendationHistory h) {
            return new HistorySummary(h.getId(), h.getHospital().getName(),
                    h.getTreatmentName(), h.getOverallScore(), h.getRank(),
                    h.getCreatedAt() != null ? h.getCreatedAt().toString() : "");
        }
    }

    record CostAnalysis(String hospitalName, String city,
                        double cost, double successRate, double qualityRating) {}
}
