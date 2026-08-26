package com.hospital.optimizer.controller;

import com.hospital.optimizer.audit.AuditLog;
import com.hospital.optimizer.audit.AuditLogRepository;
import com.hospital.optimizer.audit.AuditService;
import com.hospital.optimizer.entity.RecommendationHistory;
import com.hospital.optimizer.service.ExcelExportService;
import com.hospital.optimizer.service.RecommendationService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.*;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.io.*;
import java.security.Principal;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;

@RestController
@RequestMapping("/api/v1/export")
@RequiredArgsConstructor
@Slf4j
public class ExportController {

    private final ExcelExportService    excelExportService;
    private final RecommendationService recommendationService;
    private final AuditService          auditService;
    private final AuditLogRepository    auditRepo;

    // ── Excel export ──────────────────────────────────────────
    @GetMapping("/excel")
    public ResponseEntity<byte[]> exportExcel(Principal principal,
                                               HttpServletRequest request) throws IOException {
        String username = principal.getName();
        List<RecommendationHistory> history = recommendationService.getUserHistory(username);

        ByteArrayOutputStream out =
                excelExportService.exportRecommendationHistory(history, username);

        String filename = "hospital-recommendations-" + username + "-"
                + LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMdd-HHmm"))
                + ".xlsx";

        auditService.log(username, AuditLog.AuditAction.REPORT_EXPORTED,
                "Excel export: " + history.size() + " records", request);

        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(
                        "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"))
                .header(HttpHeaders.CONTENT_DISPOSITION,
                        "attachment; filename=\"" + filename + "\"")
                .header(HttpHeaders.CACHE_CONTROL, "no-cache, no-store, must-revalidate")
                .body(out.toByteArray());
    }

    // ── CSV export ────────────────────────────────────────────
    @GetMapping("/csv")
    public void exportCsv(Principal principal,
                           HttpServletResponse response,
                           HttpServletRequest request) throws IOException {
        String username = principal.getName();
        List<RecommendationHistory> history = recommendationService.getUserHistory(username);

        String filename = "recommendations-" + username + "-"
                + LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMdd")) + ".csv";

        response.setContentType("text/csv; charset=UTF-8");
        response.setHeader(HttpHeaders.CONTENT_DISPOSITION,
                "attachment; filename=\"" + filename + "\"");
        // UTF-8 BOM for Excel compatibility
        response.getOutputStream().write(new byte[]{(byte) 0xEF, (byte) 0xBB, (byte) 0xBF});

        try (PrintWriter writer = response.getWriter()) {
            writer.println("Rank,Hospital,City,Treatment,Cost (INR),Overall Score,"
                         + "Success Score,Cost Score,Quality Score,Insurance Score,Generated At");

            for (RecommendationHistory rec : history) {
                writer.printf("%d,\"%s\",\"%s\",\"%s\",%.2f,%.2f,%.2f,%.2f,%.2f,%.2f,\"%s\"%n",
                        safe(rec.getRank()),
                        esc(rec.getHospital().getName()),
                        esc(rec.getHospital().getCity()),
                        esc(rec.getTreatmentName()),
                        rec.getEstimatedCost() != null ? rec.getEstimatedCost().doubleValue() : 0.0,
                        safe(rec.getOverallScore()),
                        safe(rec.getSuccessScore()),
                        safe(rec.getCostScore()),
                        safe(rec.getQualityScore()),
                        safe(rec.getInsuranceScore()),
                        rec.getCreatedAt() != null
                                ? rec.getCreatedAt().format(DateTimeFormatter.ISO_LOCAL_DATE_TIME) : "");
            }
        }

        auditService.log(username, AuditLog.AuditAction.REPORT_EXPORTED,
                "CSV export: " + history.size() + " records", request);
        log.info("CSV export: {} records for user={}", history.size(), username);
    }

    // ── Admin: audit log CSV export ───────────────────────────
    @GetMapping("/admin/audit")
    @PreAuthorize("hasRole('ADMIN')")
    public void exportAuditCsv(HttpServletResponse response) throws IOException {
        response.setContentType("text/csv; charset=UTF-8");
        response.setHeader(HttpHeaders.CONTENT_DISPOSITION,
                "attachment; filename=\"audit-log.csv\"");
        response.getOutputStream().write(new byte[]{(byte) 0xEF, (byte) 0xBB, (byte) 0xBF});

        try (PrintWriter writer = response.getWriter()) {
            writer.println("ID,Username,Action,Details,IP Address,Timestamp");
            auditRepo.findAll().forEach(a ->
                    writer.printf("%d,\"%s\",\"%s\",\"%s\",\"%s\",\"%s\"%n",
                            a.getId(), esc(a.getUsername()), a.getAction().name(),
                            esc(a.getDetails()), esc(a.getIpAddress()),
                            a.getCreatedAt() != null
                                    ? a.getCreatedAt().format(DateTimeFormatter.ISO_LOCAL_DATE_TIME) : ""));
        }
    }

    private String esc(String v) { return v == null ? "" : v.replace("\"", "\"\""); }
    private double safe(Double v)  { return v  != null ? v  : 0.0; }
    private int    safe(Integer v) { return v  != null ? v  : 0;   }
}
