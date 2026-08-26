package com.hospital.optimizer.audit;

import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import java.time.LocalDateTime;

@Service
@Slf4j
@RequiredArgsConstructor
public class AuditService {

    private final AuditLogRepository auditRepo;

    @Async("taskExecutor")
    public void log(String username, AuditLog.AuditAction action,
                    String details, HttpServletRequest request) {
        try {
            AuditLog entry = AuditLog.builder()
                    .username(username != null ? username : "anonymous")
                    .action(action)
                    .details(details)
                    .ipAddress(extractIp(request))
                    .userAgent(request != null ? truncate(request.getHeader("User-Agent"), 255) : null)
                    .createdAt(LocalDateTime.now())
                    .build();
            auditRepo.save(entry);
            log.debug("AUDIT [{}] {} — {}", action, username, details);
        } catch (Exception e) {
            log.warn("Audit log write failed: {}", e.getMessage());
        }
    }

    @Async("taskExecutor")
    public void log(String username, AuditLog.AuditAction action, String details) {
        log(username, action, details, null);
    }

    private String extractIp(HttpServletRequest req) {
        if (req == null) return null;
        String fwd = req.getHeader("X-Forwarded-For");
        return (fwd != null && !fwd.isBlank()) ? fwd.split(",")[0].trim() : req.getRemoteAddr();
    }

    private String truncate(String v, int max) {
        return v == null ? null : (v.length() <= max ? v : v.substring(0, max));
    }
}
