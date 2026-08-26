package com.hospital.optimizer.algorithm;

import com.hospital.optimizer.dto.HospitalScoreDTO;
import com.hospital.optimizer.entity.*;
import org.junit.jupiter.api.*;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.math.BigDecimal;
import java.util.*;

import static org.assertj.core.api.Assertions.*;

@DisplayName("RecommendationEngine — Unit Tests")
class RecommendationEngineTest {

    private RecommendationEngine engine;

    @BeforeEach
    void setUp() { engine = new RecommendationEngine(); }

    // ── Basic contract ────────────────────────────────────────

    @Test
    @DisplayName("Returns empty list when no candidates provided")
    void emptyInput_returnsEmpty() {
        assertThat(engine.rank(Collections.emptyList(), null, BigDecimal.valueOf(999999)))
                .isEmpty();
    }

    @Test
    @DisplayName("Returns null-safe empty list")
    void nullInput_returnsEmpty() {
        assertThat(engine.rank(null, null, BigDecimal.valueOf(999999)))
                .isEmpty();
    }

    @Test
    @DisplayName("Returns maximum 5 hospitals regardless of input size")
    void rank_capsAtFive() {
        assertThat(engine.rank(buildCandidates(10), null, BigDecimal.valueOf(999999)))
                .hasSize(5);
    }

    @Test
    @DisplayName("Returns all hospitals when fewer than 5 candidates")
    void rank_returnsAll_whenFewerThanFive() {
        assertThat(engine.rank(buildCandidates(3), null, BigDecimal.valueOf(999999)))
                .hasSize(3);
    }

    // ── Ranking order ─────────────────────────────────────────

    @Test
    @DisplayName("Results are sorted descending by overallScore")
    void rank_sortedDescending() {
        var result = engine.rank(buildCandidates(5), null, BigDecimal.valueOf(999999));
        for (int i = 1; i < result.size(); i++) {
            assertThat(result.get(i - 1).getOverallScore())
                    .isGreaterThanOrEqualTo(result.get(i).getOverallScore());
        }
    }

    @Test
    @DisplayName("Ranks are assigned sequentially starting at 1")
    void rank_sequentialRanks() {
        var result = engine.rank(buildCandidates(5), null, BigDecimal.valueOf(999999));
        for (int i = 0; i < result.size(); i++) {
            assertThat(result.get(i).getRank()).isEqualTo(i + 1);
        }
    }

    // ── Score range ───────────────────────────────────────────

    @Test
    @DisplayName("Overall score is always within 0–100")
    void overallScore_inRange() {
        var result = engine.rank(buildCandidates(5), null, BigDecimal.valueOf(999999));
        result.forEach(h -> assertThat(h.getOverallScore()).isBetween(0.0, 100.0));
    }

    @Test
    @DisplayName("Sub-scores are within 0–100")
    void subScores_inRange() {
        var result = engine.rank(buildCandidates(5), null, BigDecimal.valueOf(999999));
        result.forEach(h -> {
            assertThat(h.getSuccessScore()).isBetween(0.0, 100.0);
            assertThat(h.getCostScore()).isBetween(0.0, 100.0);
            assertThat(h.getQualityScore()).isBetween(0.0, 100.0);
            assertThat(h.getInsuranceScore()).isBetween(0.0, 100.0);
        });
    }

    // ── Cost scoring (inverse) ────────────────────────────────

    @Test
    @DisplayName("Cheapest hospital gets cost score 100")
    void costScore_cheapestGets100() {
        var cheap     = buildCandidate(1L, "Cheap",     BigDecimal.valueOf(10_000), 85.0, 3.5, null);
        var expensive = buildCandidate(2L, "Expensive", BigDecimal.valueOf(500_000), 85.0, 3.5, null);

        var result = engine.rank(List.of(cheap, expensive), null, BigDecimal.valueOf(999_999));

        var cheapResult = result.stream().filter(h -> h.getHospitalName().equals("Cheap")).findFirst().orElseThrow();
        assertThat(cheapResult.getCostScore()).isEqualTo(100.0);
    }

    @Test
    @DisplayName("Most expensive hospital gets cost score 0")
    void costScore_mostExpensiveGetsZero() {
        var cheap     = buildCandidate(1L, "Cheap",     BigDecimal.valueOf(10_000), 85.0, 3.5, null);
        var expensive = buildCandidate(2L, "Expensive", BigDecimal.valueOf(500_000), 85.0, 3.5, null);

        var result = engine.rank(List.of(cheap, expensive), null, BigDecimal.valueOf(999_999));

        var expResult = result.stream().filter(h -> h.getHospitalName().equals("Expensive")).findFirst().orElseThrow();
        assertThat(expResult.getCostScore()).isEqualTo(0.0);
    }

    @Test
    @DisplayName("Equal costs — all hospitals score 100 on cost (no differentiator)")
    void costScore_equalCosts_all100() {
        var candidates = List.of(
                buildCandidate(1L, "A", BigDecimal.valueOf(50_000), 90.0, 4.0, null),
                buildCandidate(2L, "B", BigDecimal.valueOf(50_000), 85.0, 3.5, null),
                buildCandidate(3L, "C", BigDecimal.valueOf(50_000), 80.0, 3.0, null)
        );
        var result = engine.rank(candidates, null, BigDecimal.valueOf(999_999));
        result.forEach(h -> assertThat(h.getCostScore()).isEqualTo(100.0));
    }

    // ── Success scoring ───────────────────────────────────────

    @Test
    @DisplayName("Success score equals success rate directly (both 0–100)")
    void successScore_equalsRate() {
        var candidate = buildCandidate(1L, "Test", BigDecimal.valueOf(100_000), 87.5, 4.0, null);
        var result = engine.rank(List.of(candidate), null, BigDecimal.valueOf(999_999));
        assertThat(result.get(0).getSuccessScore()).isEqualTo(87.5);
    }

    // ── Quality scoring ───────────────────────────────────────

    @ParameterizedTest(name = "rating={0} → qualityScore≈{1}")
    @CsvSource({"1.0,0.0", "3.0,50.0", "5.0,100.0"})
    @DisplayName("Quality score maps 1–5 rating to 0–100")
    void qualityScore_mapsCorrectly(double rating, double expected) {
        var candidate = buildCandidate(1L, "Test", BigDecimal.valueOf(100_000), 80.0, rating, null);
        var result = engine.rank(List.of(candidate), null, BigDecimal.valueOf(999_999));
        assertThat(result.get(0).getQualityScore()).isCloseTo(expected, within(0.1));
    }

    // ── Insurance scoring ─────────────────────────────────────

    @Test
    @DisplayName("Insurance score 100 when coverage >= 70%")
    void insuranceScore_highCoverage_100() {
        var ip = InsuranceProvider.builder()
                .providerName("StarHealth").coveragePercent(80.0).isActive(true).build();
        var candidate = buildCandidate(1L, "Apollo", BigDecimal.valueOf(100_000), 85.0, 4.5, List.of(ip));

        var result = engine.rank(List.of(candidate), "StarHealth", BigDecimal.valueOf(999_999));
        assertThat(result.get(0).getInsuranceScore()).isEqualTo(100.0);
    }

    @Test
    @DisplayName("Insurance score 50 when coverage 30–69%")
    void insuranceScore_midCoverage_50() {
        var ip = InsuranceProvider.builder()
                .providerName("StarHealth").coveragePercent(50.0).isActive(true).build();
        var candidate = buildCandidate(1L, "Hospital", BigDecimal.valueOf(100_000), 85.0, 4.0, List.of(ip));

        var result = engine.rank(List.of(candidate), "StarHealth", BigDecimal.valueOf(999_999));
        assertThat(result.get(0).getInsuranceScore()).isEqualTo(50.0);
    }

    @Test
    @DisplayName("Insurance score 0 when provider not accepted")
    void insuranceScore_noMatch_0() {
        var candidate = buildCandidate(1L, "Hospital", BigDecimal.valueOf(100_000), 85.0, 4.0, List.of());
        var result = engine.rank(List.of(candidate), "UnknownInsurance", BigDecimal.valueOf(999_999));
        assertThat(result.get(0).getInsuranceScore()).isEqualTo(0.0);
    }

    @Test
    @DisplayName("Neutral insurance score (50) when patient has no insurance preference")
    void insuranceScore_noPreference_neutral() {
        var candidate = buildCandidate(1L, "Hospital", BigDecimal.valueOf(100_000), 85.0, 4.0, List.of());
        var result = engine.rank(List.of(candidate), null, BigDecimal.valueOf(999_999));
        assertThat(result.get(0).getInsuranceScore()).isEqualTo(50.0);
    }

    // ── Budget flag ───────────────────────────────────────────

    @Test
    @DisplayName("withinBudget flag is correct")
    void withinBudget_flagSetCorrectly() {
        var cheap     = buildCandidate(1L, "Cheap",    BigDecimal.valueOf(50_000), 85.0, 4.0, null);
        var expensive = buildCandidate(2L, "Expensive",BigDecimal.valueOf(300_000),85.0, 4.0, null);
        BigDecimal budget = BigDecimal.valueOf(100_000);

        var result = engine.rank(List.of(cheap, expensive), null, budget);

        var cheapR = result.stream().filter(h -> h.getHospitalName().equals("Cheap")).findFirst().orElseThrow();
        var expR   = result.stream().filter(h -> h.getHospitalName().equals("Expensive")).findFirst().orElseThrow();

        assertThat(cheapR.isWithinBudget()).isTrue();
        assertThat(expR.isWithinBudget()).isFalse();
    }

    // ── Formula accuracy ──────────────────────────────────────

    @Test
    @DisplayName("Overall score formula: 0.4×S + 0.3×C + 0.2×Q + 0.1×I")
    void overallScore_formulaCorrect() {
        // Single candidate, equal costs → costScore=100, rating=3→qualityScore=50
        // successRate=80 → successScore=80, no insurance → insuranceScore=50
        // Expected = 0.4×80 + 0.3×100 + 0.2×50 + 0.1×50 = 32+30+10+5 = 77.0
        var candidate = buildCandidate(1L, "Test", BigDecimal.valueOf(100_000), 80.0, 3.0, List.of());
        var result = engine.rank(List.of(candidate), null, BigDecimal.valueOf(999_999));

        assertThat(result.get(0).getOverallScore()).isCloseTo(77.0, within(0.5));
    }

    // ── Helpers ───────────────────────────────────────────────

    private List<HospitalTreatment> buildCandidates(int count) {
        List<HospitalTreatment> list = new ArrayList<>();
        for (long i = 1; i <= count; i++) {
            list.add(buildCandidate(i, "Hospital " + i,
                    BigDecimal.valueOf(50_000 + i * 10_000),
                    70.0 + i * 2, 3.0 + (i * 0.2), null));
        }
        return list;
    }

    private HospitalTreatment buildCandidate(Long id, String name, BigDecimal cost,
                                             double successRate, double qualityRating,
                                             List<InsuranceProvider> providers) {
        Hospital hospital = Hospital.builder()
                .id(id).name(name).city("TestCity")
                .qualityRating(qualityRating).isActive(true)
                .insuranceProviders(providers != null ? providers : Collections.emptyList())
                .build();
        Treatment treatment = Treatment.builder().id(1L).name("Test Treatment").build();
        return HospitalTreatment.builder()
                .id(id).hospital(hospital).treatment(treatment)
                .cost(cost).successRate(successRate).avgDurationDays(5).build();
    }
}
