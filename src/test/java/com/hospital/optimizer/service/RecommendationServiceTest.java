package com.hospital.optimizer.service;

import com.hospital.optimizer.algorithm.RecommendationEngine;
import com.hospital.optimizer.dto.*;
import com.hospital.optimizer.entity.*;
import com.hospital.optimizer.repository.*;
import com.hospital.optimizer.service.impl.RecommendationServiceImpl;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.*;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.PageRequest;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.*;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@DisplayName("RecommendationServiceImpl — Unit Tests")
class RecommendationServiceTest {

    @Mock HospitalTreatmentRepository htRepo;
    @Mock RecommendationHistoryRepository historyRepo;
    @Mock PatientDetailsRepository patientDetailsRepo;
    @Mock UserRepository userRepo;
    @Mock HospitalRepository hospitalRepo;
    @Mock RecommendationEngine engine;

    @InjectMocks RecommendationServiceImpl service;

    private User mockUser;
    private PatientDetails mockPatient;
    private PatientRequestDTO validRequest;

    @BeforeEach
    void setUp() {
        mockUser = User.builder()
                .id(1L).username("testuser").email("test@test.com")
                .role(User.Role.ROLE_USER).enabled(true)
                .createdAt(LocalDateTime.now()).build();

        mockPatient = PatientDetails.builder()
                .id(10L).user(mockUser)
                .fullName("Test Patient").age(45)
                .city("Mumbai").treatmentType("Cardiac Bypass Surgery")
                .insuranceProvider("Star Health")
                .budget(BigDecimal.valueOf(350_000))
                .createdAt(LocalDateTime.now()).build();

        validRequest = PatientRequestDTO.builder()
                .fullName("Test Patient").age(45).city("Mumbai")
                .treatmentType("Cardiac Bypass Surgery")
                .insuranceProvider("Star Health")
                .budget(BigDecimal.valueOf(350_000))
                .build();
    }

    // ── Happy path ────────────────────────────────────────────

    @Test
    @DisplayName("Returns top-5 hospitals for valid request with city match")
    void recommend_validRequest_returnsResults() {
        when(userRepo.findByUsername("testuser")).thenReturn(Optional.of(mockUser));
        when(patientDetailsRepo.save(any())).thenReturn(mockPatient);
        when(htRepo.findByTreatmentAndCity(anyString(), anyString()))
                .thenReturn(buildHospitalTreatments(6));
        when(engine.rank(anyList(), anyString(), any(BigDecimal.class)))
                .thenReturn(buildScoredHospitals(5));

        RecommendationResponseDTO result = service.recommend(validRequest, "testuser");

        assertThat(result).isNotNull();
        assertThat(result.getTopHospitals()).hasSize(5);
        assertThat(result.getSessionId()).isEqualTo(10L);
        assertThat(result.getGeneratedAt()).isNotNull();
        verify(patientDetailsRepo).save(any(PatientDetails.class));
    }

    @Test
    @DisplayName("Falls back to national search when no city match")
    void recommend_noCityMatch_fallsBackNational() {
        when(userRepo.findByUsername("testuser")).thenReturn(Optional.of(mockUser));
        when(patientDetailsRepo.save(any())).thenReturn(mockPatient);
        when(htRepo.findByTreatmentAndCity(anyString(), anyString()))
                .thenReturn(Collections.emptyList()); // no city results
        when(htRepo.findByTreatmentName(anyString()))
                .thenReturn(buildHospitalTreatments(3)); // national fallback
        when(engine.rank(anyList(), anyString(), any(BigDecimal.class)))
                .thenReturn(buildScoredHospitals(3));

        RecommendationResponseDTO result = service.recommend(validRequest, "testuser");

        verify(htRepo).findByTreatmentName(anyString());
        assertThat(result.getTopHospitals()).hasSize(3);
    }

    @Test
    @DisplayName("Returns empty response when no candidates at all")
    void recommend_noCandidates_returnsEmpty() {
        when(userRepo.findByUsername("testuser")).thenReturn(Optional.of(mockUser));
        when(patientDetailsRepo.save(any())).thenReturn(mockPatient);
        when(htRepo.findByTreatmentAndCity(anyString(), anyString()))
                .thenReturn(Collections.emptyList());
        when(htRepo.findByTreatmentName(anyString()))
                .thenReturn(Collections.emptyList());

        RecommendationResponseDTO result = service.recommend(validRequest, "testuser");

        assertThat(result.getTopHospitals()).isEmpty();
        // Engine should NOT be called when no candidates
        verify(engine, never()).rank(anyList(), anyString(), any(BigDecimal.class));
    }

    @Test
    @DisplayName("Throws exception when user not found")
    void recommend_userNotFound_throwsException() {
        when(userRepo.findByUsername("unknown")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.recommend(validRequest, "unknown"))
                .isInstanceOf(RuntimeException.class)
                .hasMessageContaining("User not found");
    }

    // ── History ───────────────────────────────────────────────

    @Test
    @DisplayName("Returns history for valid user")
    void getUserHistory_validUser_returnsHistory() {
        when(userRepo.findByUsername("testuser")).thenReturn(Optional.of(mockUser));
        when(historyRepo.findByUserIdOrderByCreatedAtDesc(1L))
                .thenReturn(buildHistory(5));

        List<RecommendationHistory> result = service.getUserHistory("testuser");

        assertThat(result).hasSize(5);
        verify(historyRepo).findByUserIdOrderByCreatedAtDesc(1L);
    }

    @Test
    @DisplayName("Returns session history ordered by rank")
    void getSessionHistory_returnsOrderedByRank() {
        when(historyRepo.findByPatientDetailsIdOrderByRank(10L))
                .thenReturn(buildHistory(3));

        List<RecommendationHistory> result = service.getSessionHistory(10L);
        assertThat(result).hasSize(3);
    }

    @Test
    @DisplayName("countByUser returns 0 for unknown user")
    void countByUser_unknownUser_returnsZero() {
        when(userRepo.findByUsername("ghost")).thenReturn(Optional.empty());
        assertThat(service.countByUser("ghost")).isEqualTo(0L);
    }

    @Test
    @DisplayName("Summary stats populated correctly in response")
    void recommend_summaryStats_calculated() {
        when(userRepo.findByUsername("testuser")).thenReturn(Optional.of(mockUser));
        when(patientDetailsRepo.save(any())).thenReturn(mockPatient);
        when(htRepo.findByTreatmentAndCity(anyString(), anyString()))
                .thenReturn(buildHospitalTreatments(3));

        List<HospitalScoreDTO> scored = buildScoredHospitals(3);
        when(engine.rank(anyList(), anyString(), any(BigDecimal.class))).thenReturn(scored);

        RecommendationResponseDTO result = service.recommend(validRequest, "testuser");

        assertThat(result.getMinCost()).isNotNull();
        assertThat(result.getMaxCost()).isNotNull();
        assertThat(result.getAvgCost()).isNotNull();
        assertThat(result.getBestValueHospital()).isNotBlank();
        assertThat(result.getHighestSuccessHospital()).isNotBlank();
    }

    // ── Helpers ───────────────────────────────────────────────

    private List<HospitalTreatment> buildHospitalTreatments(int count) {
        List<HospitalTreatment> list = new ArrayList<>();
        for (long i = 1; i <= count; i++) {
            Hospital h = Hospital.builder().id(i).name("Hospital " + i)
                    .city("Mumbai").qualityRating(4.0 + (i * 0.1)).isActive(true)
                    .insuranceProviders(List.of()).build();
            Treatment t = Treatment.builder().id(1L).name("Cardiac Bypass Surgery").build();
            list.add(HospitalTreatment.builder()
                    .id(i).hospital(h).treatment(t)
                    .cost(BigDecimal.valueOf(100_000 + i * 20_000))
                    .successRate(85.0 + i).avgDurationDays(5).build());
        }
        return list;
    }

    private List<HospitalScoreDTO> buildScoredHospitals(int count) {
        List<HospitalScoreDTO> list = new ArrayList<>();
        for (int i = 1; i <= count; i++) {
            list.add(HospitalScoreDTO.builder()
                    .hospitalId((long) i)
                    .hospitalName("Hospital " + i)
                    .city("Mumbai")
                    .treatmentCost(BigDecimal.valueOf(100_000 + i * 10_000))
                    .successRate(90.0 - i)
                    .overallScore(90.0 - i)
                    .successScore(90.0 - i)
                    .costScore(80.0 - i)
                    .qualityScore(85.0)
                    .insuranceScore(100.0)
                    .rank(i)
                    .withinBudget(true)
                    .estimatedOutOfPocket(BigDecimal.valueOf(30_000))
                    .build());
        }
        return list;
    }

    private List<RecommendationHistory> buildHistory(int count) {
        List<RecommendationHistory> list = new ArrayList<>();
        for (int i = 1; i <= count; i++) {
            Hospital h = Hospital.builder().id((long) i).name("Hospital " + i).city("Mumbai").build();
            list.add(RecommendationHistory.builder()
                    .id((long) i).user(mockUser).hospital(h)
                    .overallScore(85.0 - i).rank(i)
                    .treatmentName("Cardiac Bypass Surgery")
                    .estimatedCost(BigDecimal.valueOf(80_000))
                    .createdAt(LocalDateTime.now()).build());
        }
        return list;
    }
}
