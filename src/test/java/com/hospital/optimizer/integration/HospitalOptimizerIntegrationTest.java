package com.hospital.optimizer.integration;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.hospital.optimizer.dto.PatientRequestDTO;
import com.hospital.optimizer.entity.User;
import com.hospital.optimizer.repository.*;
import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@AutoConfigureMockMvc
@ActiveProfiles("test")
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
@DisplayName("Hospital Optimizer — Integration Tests")
class HospitalOptimizerIntegrationTest {

    @Autowired MockMvc         mockMvc;
    @Autowired ObjectMapper    objectMapper;
    @Autowired UserRepository  userRepo;
    @Autowired HospitalRepository hospitalRepo;

    // ── Auth pages ────────────────────────────────────────────

    @Test @Order(1)
    @DisplayName("Login page is publicly accessible")
    void loginPage_public_returns200() throws Exception {
        mockMvc.perform(get("/auth/login"))
                .andExpect(status().isOk())
                .andExpect(view().name("auth/login"));
    }

    @Test @Order(2)
    @DisplayName("Register page is publicly accessible")
    void registerPage_public_returns200() throws Exception {
        mockMvc.perform(get("/auth/register"))
                .andExpect(status().isOk())
                .andExpect(view().name("auth/register"));
    }

    @Test @Order(3)
    @DisplayName("Dashboard redirects to login when unauthenticated")
    void dashboard_unauthenticated_redirectsToLogin() throws Exception {
        mockMvc.perform(get("/dashboard"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrlPattern("**/auth/login"));
    }

    @Test @Order(4)
    @DisplayName("API endpoints redirect to login when unauthenticated")
    void apiEndpoints_unauthenticated_redirectsToLogin() throws Exception {
        mockMvc.perform(get("/api/v1/hospitals"))
                .andExpect(status().is3xxRedirection());
    }

    // ── Authenticated pages ───────────────────────────────────

    @Test @Order(5)
    @WithMockUser(username = "demouser", roles = "USER")
    @DisplayName("Dashboard loads with model attributes when authenticated")
    void dashboard_authenticated_returns200WithModel() throws Exception {
        mockMvc.perform(get("/dashboard"))
                .andExpect(status().isOk())
                .andExpect(view().name("dashboard/index"))
                .andExpect(model().attributeExists(
                        "recentHistory", "totalRecommendations",
                        "uniqueHospitals", "avgScore"));
    }

    @Test @Order(6)
    @WithMockUser(username = "demouser", roles = "USER")
    @DisplayName("Patient form loads with all dropdowns")
    void patientForm_authenticated_returnsFormWithDropdowns() throws Exception {
        mockMvc.perform(get("/patient/form"))
                .andExpect(status().isOk())
                .andExpect(view().name("patient/form"))
                .andExpect(model().attributeExists(
                        "request", "insuranceProviders", "cities", "treatments"));
    }

    @Test @Order(7)
    @WithMockUser(username = "demouser", roles = "USER")
    @DisplayName("Patient form submission with missing city returns validation error")
    void patientForm_missingCity_returnsFormWithError() throws Exception {
        mockMvc.perform(post("/patient/recommend").with(csrf())
                        .param("fullName",      "Test Patient")
                        .param("age",           "35")
                        .param("treatmentType", "Cardiac Bypass Surgery")
                        .param("budget",        "200000"))
                .andExpect(status().isOk())
                .andExpect(view().name("patient/form"))
                .andExpect(model().hasErrors());
    }

    @Test @Order(8)
    @WithMockUser(username = "demouser", roles = "USER")
    @DisplayName("Recommendation history page loads")
    void history_authenticated_returns200() throws Exception {
        mockMvc.perform(get("/recommendation/history"))
                .andExpect(status().isOk())
                .andExpect(view().name("recommendation/history"))
                .andExpect(model().attributeExists("history"));
    }

    @Test @Order(9)
    @WithMockUser(username = "demouser", roles = "USER")
    @DisplayName("Hospital comparison page loads")
    void compare_authenticated_returns200() throws Exception {
        mockMvc.perform(get("/hospital/compare"))
                .andExpect(status().isOk())
                .andExpect(view().name("hospital/compare"))
                .andExpect(model().attributeExists("allHospitals"));
    }

    @Test @Order(10)
    @WithMockUser(username = "demouser", roles = "USER")
    @DisplayName("Cost analysis page loads with treatment lists")
    void costAnalysis_authenticated_returns200() throws Exception {
        mockMvc.perform(get("/recommendation/cost-analysis"))
                .andExpect(status().isOk())
                .andExpect(view().name("recommendation/cost-analysis"))
                .andExpect(model().attributeExists("treatments", "cities"));
    }

    @Test @Order(11)
    @WithMockUser(username = "demouser", roles = "USER")
    @DisplayName("Profile page loads")
    void profile_authenticated_returns200() throws Exception {
        mockMvc.perform(get("/profile"))
                .andExpect(status().isOk())
                .andExpect(view().name("profile/index"))
                .andExpect(model().attributeExists("user", "totalSearches"));
    }

    // ── Admin access ──────────────────────────────────────────

    @Test @Order(12)
    @WithMockUser(username = "demouser", roles = "USER")
    @DisplayName("Admin panel forbidden for regular user")
    void adminPanel_regularUser_returns403() throws Exception {
        mockMvc.perform(get("/admin"))
                .andExpect(status().isForbidden());
    }

    @Test @Order(13)
    @WithMockUser(username = "admin", roles = "ADMIN")
    @DisplayName("Admin dashboard accessible for ADMIN role")
    void adminPanel_admin_returns200() throws Exception {
        mockMvc.perform(get("/admin"))
                .andExpect(status().isOk())
                .andExpect(view().name("admin/dashboard"));
    }

    @Test @Order(14)
    @WithMockUser(username = "admin", roles = "ADMIN")
    @DisplayName("Admin hospitals page loads")
    void adminHospitals_admin_returns200() throws Exception {
        mockMvc.perform(get("/admin/hospitals"))
                .andExpect(status().isOk())
                .andExpect(view().name("admin/hospitals"))
                .andExpect(model().attributeExists("hospitals"));
    }

    @Test @Order(15)
    @WithMockUser(username = "admin", roles = "ADMIN")
    @DisplayName("Admin users page loads")
    void adminUsers_admin_returns200() throws Exception {
        mockMvc.perform(get("/admin/users"))
                .andExpect(status().isOk())
                .andExpect(view().name("admin/users"))
                .andExpect(model().attributeExists("users"));
    }

    // ── REST API ──────────────────────────────────────────────

    @Test @Order(16)
    @WithMockUser(username = "demouser", roles = "USER")
    @DisplayName("GET /api/v1/hospitals returns JSON array")
    void apiGetHospitals_authenticated_returnsJson() throws Exception {
        mockMvc.perform(get("/api/v1/hospitals")
                        .accept(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(content().contentType(MediaType.APPLICATION_JSON));
    }

    @Test @Order(17)
    @WithMockUser(username = "demouser", roles = "USER")
    @DisplayName("GET /api/v1/cities returns list")
    void apiGetCities_returns200() throws Exception {
        mockMvc.perform(get("/api/v1/cities")
                        .accept(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk());
    }

    @Test @Order(18)
    @WithMockUser(username = "demouser", roles = "USER")
    @DisplayName("GET /api/v1/treatments returns list")
    void apiGetTreatments_returns200() throws Exception {
        mockMvc.perform(get("/api/v1/treatments")
                        .accept(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk());
    }

    @Test @Order(19)
    @WithMockUser(username = "demouser", roles = "USER")
    @DisplayName("POST /api/v1/recommend with invalid body returns 400")
    void apiRecommend_invalidBody_returns400() throws Exception {
        PatientRequestDTO badRequest = new PatientRequestDTO();
        // Missing required fields → should fail @Valid

        mockMvc.perform(post("/api/v1/recommend").with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(badRequest)))
                .andExpect(status().isBadRequest());
    }

    @Test @Order(20)
    @WithMockUser(username = "demouser", roles = "USER")
    @DisplayName("GET /api/v1/history returns JSON array")
    void apiGetHistory_authenticated_returnsJson() throws Exception {
        mockMvc.perform(get("/api/v1/history")
                        .accept(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(content().contentType(MediaType.APPLICATION_JSON));
    }

    @Test @Order(21)
    @DisplayName("Health check endpoint is publicly accessible")
    void actuatorHealth_public_returnsUp() throws Exception {
        mockMvc.perform(get("/actuator/health"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("UP"));
    }

    @Test @Order(22)
    @WithMockUser(username = "demouser", roles = "USER")
    @DisplayName("Results page redirects to form without flash attribute")
    void results_noFlash_redirectsToForm() throws Exception {
        mockMvc.perform(get("/recommendation/results"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/patient/form"));
    }

    @Test @Order(23)
    @WithMockUser(username = "demouser", roles = "USER")
    @DisplayName("Export CSV endpoint returns correct content type")
    void exportCsv_authenticated_returnsCsvContentType() throws Exception {
        mockMvc.perform(get("/api/v1/export/csv"))
                .andExpect(status().isOk())
                .andExpect(header().string("Content-Disposition",
                        org.hamcrest.Matchers.containsString("attachment")));
    }

    @Test @Order(24)
    @WithMockUser(username = "demouser", roles = "USER")
    @DisplayName("Excel export endpoint returns correct content type")
    void exportExcel_authenticated_returnsExcelContentType() throws Exception {
        mockMvc.perform(get("/api/v1/export/excel"))
                .andExpect(status().isOk())
                .andExpect(header().string("Content-Type",
                        org.hamcrest.Matchers.containsString("spreadsheetml")));
    }
}
