package com.hospital.optimizer.algorithm;

import com.hospital.optimizer.dto.HospitalScoreDTO;
import com.hospital.optimizer.entity.HospitalTreatment;
import com.hospital.optimizer.entity.Hospital;
import com.hospital.optimizer.entity.InsuranceProvider;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.*;
import java.util.stream.Collectors;

/**
 * Core recommendation ranking algorithm.
 *
 * Formula: Overall = 0.40 × SuccessScore
 *                  + 0.30 × CostScore
 *                  + 0.20 × QualityScore
 *                  + 0.10 × InsuranceScore
 *
 * All sub-scores are normalised to 0–100 before weighting.
 *
 * Normalisation strategies:
 *  - SuccessScore:   Direct — successRate already 0–100.
 *  - CostScore:      Inverse min-max — lowest cost scores 100, highest scores 0.
 *  - QualityScore:   Linear map — (rating−1)/4 × 100 (rating scale 1–5).
 *  - InsuranceScore: Tiered — ≥70% coverage→100, 30–69%→50, 1–29%→25, none→0,
 *                             no preference→50 (neutral, not penalised).
 */
@Component
public class RecommendationEngine {

    private static final double WEIGHT_SUCCESS   = 0.40;
    private static final double WEIGHT_COST      = 0.30;
    private static final double WEIGHT_QUALITY   = 0.20;
    private static final double WEIGHT_INSURANCE = 0.10;
    private static final int    TOP_N            = 5;

    /**
     * Ranks hospital-treatment candidates for a patient query.
     *
     * @param candidates      HospitalTreatment records matching the treatment + city filter
     * @param insuranceProvider Patient's insurance provider name (may be null/blank)
     * @param budget          Patient's maximum budget
     * @return Sorted, ranked list of up to TOP_N HospitalScoreDTOs
     */
    public List<HospitalScoreDTO> rank(List<HospitalTreatment> candidates,
                                       String insuranceProvider,
                                       BigDecimal budget) {

        if (candidates == null || candidates.isEmpty()) {
            return Collections.emptyList();
        }

        CostBounds bounds = computeCostBounds(candidates);

        List<HospitalScoreDTO> scored = candidates.stream()
                .map(ht -> score(ht, bounds, insuranceProvider, budget))
                .sorted()                          // Comparable → descending overallScore
                .limit(TOP_N)
                .collect(Collectors.toList());

        for (int i = 0; i < scored.size(); i++) {
            scored.get(i).setRank(i + 1);
        }

        return scored;
    }

    // ── Scoring ───────────────────────────────────────────────

    private HospitalScoreDTO score(HospitalTreatment ht, CostBounds bounds,
                                   String insuranceProvider, BigDecimal budget) {

        Hospital hospital = ht.getHospital();
        BigDecimal cost   = ht.getCost();

        double ss = successScore(ht.getSuccessRate());
        double cs = costScore(cost, bounds);
        double qs = qualityScore(hospital.getQualityRating());
        double is = insuranceScore(hospital, insuranceProvider);

        double overall = (WEIGHT_SUCCESS * ss)
                       + (WEIGHT_COST    * cs)
                       + (WEIGHT_QUALITY * qs)
                       + (WEIGHT_INSURANCE * is);

        double coveragePct      = coveragePercent(hospital, insuranceProvider);
        BigDecimal outOfPocket  = outOfPocket(cost, coveragePct);
        boolean withinBudget    = cost.compareTo(budget) <= 0;

        return HospitalScoreDTO.builder()
                .hospitalId(hospital.getId())
                .hospitalName(hospital.getName())
                .city(hospital.getCity())
                .qualityRating(hospital.getQualityRating())
                .treatmentName(ht.getTreatment().getName())
                .treatmentCost(cost)
                .successRate(ht.getSuccessRate())
                .avgDurationDays(ht.getAvgDurationDays())
                .insuranceProvider(insuranceProvider)
                .insuranceCoveragePercent(coveragePct)
                .successScore(round2(ss))
                .costScore(round2(cs))
                .qualityScore(round2(qs))
                .insuranceScore(round2(is))
                .overallScore(round2(overall))
                .withinBudget(withinBudget)
                .estimatedOutOfPocket(outOfPocket)
                .build();
    }

    // ── Sub-score functions ───────────────────────────────────

    /** Direct normalisation — successRate is already 0–100. */
    private double successScore(double rate) {
        return clamp(rate);
    }

    /**
     * Inverse min-max: cheapest hospital → 100, most expensive → 0.
     * Edge case: all costs equal → everyone gets 100 (cost is not a differentiator).
     */
    private double costScore(BigDecimal cost, CostBounds b) {
        BigDecimal range = b.max().subtract(b.min());
        if (range.compareTo(BigDecimal.ZERO) == 0) return 100.0;
        double score = 100.0 * b.max().subtract(cost).doubleValue() / range.doubleValue();
        return clamp(score);
    }

    /** Maps 1–5 quality rating to 0–100. */
    private double qualityScore(double rating) {
        return clamp((rating - 1.0) / 4.0 * 100.0);
    }

    /**
     * Tiered insurance score.
     * No patient preference → neutral 50 (avoids penalising self-pay patients).
     */
    private double insuranceScore(Hospital hospital, String provider) {
        if (provider == null || provider.isBlank()) return 50.0;
        double pct = coveragePercent(hospital, provider);
        if (pct >= 70) return 100.0;
        if (pct >= 30) return  50.0;
        if (pct >   0) return  25.0;
        return 0.0;
    }

    // ── Helpers ───────────────────────────────────────────────

    private double coveragePercent(Hospital hospital, String provider) {
        if (provider == null || provider.isBlank()) return 0.0;
        List<InsuranceProvider> ips = hospital.getInsuranceProviders();
        if (ips == null || ips.isEmpty()) return 0.0;
        return ips.stream()
                .filter(ip -> Boolean.TRUE.equals(ip.getIsActive())
                           && ip.getProviderName().equalsIgnoreCase(provider))
                .mapToDouble(InsuranceProvider::getCoveragePercent)
                .findFirst()
                .orElse(0.0);
    }

    private BigDecimal outOfPocket(BigDecimal cost, double coveragePct) {
        if (coveragePct <= 0) return cost;
        double covered = cost.doubleValue() * (coveragePct / 100.0);
        return BigDecimal.valueOf(cost.doubleValue() - covered)
                .setScale(2, RoundingMode.HALF_UP);
    }

    private CostBounds computeCostBounds(List<HospitalTreatment> candidates) {
        BigDecimal min = candidates.stream()
                .map(HospitalTreatment::getCost)
                .min(Comparator.naturalOrder()).orElse(BigDecimal.ZERO);
        BigDecimal max = candidates.stream()
                .map(HospitalTreatment::getCost)
                .max(Comparator.naturalOrder()).orElse(BigDecimal.ONE);
        return new CostBounds(min, max);
    }

    private double clamp(double v) { return Math.max(0.0, Math.min(100.0, v)); }

    private double round2(double v) {
        return BigDecimal.valueOf(v).setScale(2, RoundingMode.HALF_UP).doubleValue();
    }

    private record CostBounds(BigDecimal min, BigDecimal max) {}
}
