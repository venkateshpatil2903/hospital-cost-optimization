package com.hospital.optimizer.controller;

import com.hospital.optimizer.audit.AuditService;
import com.hospital.optimizer.dto.*;
import com.hospital.optimizer.entity.*;
import com.hospital.optimizer.service.*;
import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.*;

import static org.hamcrest.Matchers.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(PatientController.class)
@DisplayName("PatientController — WebMvcTest")
class PatientControllerTest {

    @Autowired MockMvc mockMvc;

    @MockBean HospitalService       hospitalService;
    @MockBean RecommendationService recommendationService;

    @BeforeEach
    void setUp() {
        when(hospitalService.getAllInsuranceProviders())
                .thenReturn(List.of("Star Health", "HDFC Ergo", "Niva Bupa"));
        when(hospitalService.getAllCities())
                .thenReturn(List.of("Mumbai", "Delhi", "Bangalore"));
        when(hospitalService.getAllTreatmentNames())
                .thenReturn(List.of("Cardiac Bypass Surgery", "Knee Replacement"));
    }

    @Test
    @WithMockUser(username = "testuser", roles = "USER")
    @DisplayName("GET /patient/form — returns form with model attributes")
    void patientForm_get_returnsFormWithDropdowns() throws Exception {
        mockMvc.perform(get("/patient/form"))
                .andExpect(status().isOk())
                .andExpect(view().name("patient/form"))
                .andExpect(model().attributeExists("request", "insuranceProviders", "cities", "treatments"))
                .andExpect(model().attribute("cities", hasItems("Mumbai", "Delhi")));
    }

    @Test
    @WithMockUser(username = "testuser", roles = "USER")
    @DisplayName("POST /patient/recommend — valid request redirects to results")
    void recommend_validRequest_redirectsToResults() throws Exception {
        RecommendationResponseDTO mockResponse = RecommendationResponseDTO.builder()
                .topHospitals(List.of(buildMockHospitalScore()))
                .generatedAt(LocalDateTime.now())
                .sessionId(1L)
                .build();

        when(recommendationService.recommend(any(PatientRequestDTO.class), eq("testuser")))
                .thenReturn(mockResponse);

        mockMvc.perform(post("/patient/recommend").with(csrf())
                        .param("fullName",          "Ravi Kumar")
                        .param("age",               "45")
                        .param("city",              "Mumbai")
                        .param("treatmentType",     "Cardiac Bypass Surgery")
                        .param("insuranceProvider", "Star Health")
                        .param("budget",            "350000"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/recommendation/results"));

        verify(recommendationService).recommend(any(PatientRequestDTO.class), eq("testuser"));
    }

    @Test
    @WithMockUser(username = "testuser", roles = "USER")
    @DisplayName("POST /patient/recommend — missing fullName returns form with error")
    void recommend_missingFullName_returnsFormWithError() throws Exception {
        mockMvc.perform(post("/patient/recommend").with(csrf())
                        .param("age",           "45")
                        .param("city",          "Mumbai")
                        .param("treatmentType", "Cardiac Bypass Surgery")
                        .param("budget",        "200000"))
                .andExpect(status().isOk())
                .andExpect(view().name("patient/form"))
                .andExpect(model().hasErrors())
                .andExpect(model().attributeHasFieldErrors("request", "fullName"));
    }

    @Test
    @WithMockUser(username = "testuser", roles = "USER")
    @DisplayName("POST /patient/recommend — budget zero returns validation error")
    void recommend_zeroBudget_returnsFormWithError() throws Exception {
        mockMvc.perform(post("/patient/recommend").with(csrf())
                        .param("fullName",      "Test")
                        .param("age",           "30")
                        .param("city",          "Delhi")
                        .param("treatmentType", "Knee Replacement")
                        .param("budget",        "0"))
                .andExpect(status().isOk())
                .andExpect(view().name("patient/form"))
                .andExpect(model().hasErrors());
    }

    @Test
    @DisplayName("GET /patient/form — unauthenticated redirects to login")
    void patientForm_unauthenticated_redirectsToLogin() throws Exception {
        mockMvc.perform(get("/patient/form"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrlPattern("**/auth/login"));
    }

    private HospitalScoreDTO buildMockHospitalScore() {
        return HospitalScoreDTO.builder()
                .hospitalId(1L).hospitalName("Apollo Mumbai").city("Mumbai")
                .qualityRating(4.8).treatmentName("Cardiac Bypass Surgery")
                .treatmentCost(BigDecimal.valueOf(280_000)).successRate(94.5)
                .avgDurationDays(7).overallScore(88.5).successScore(94.5)
                .costScore(70.0).qualityScore(95.0).insuranceScore(100.0)
                .rank(1).withinBudget(true)
                .estimatedOutOfPocket(BigDecimal.valueOf(56_000))
                .insuranceCoveragePercent(80.0).insuranceProvider("Star Health")
                .build();
    }
}
