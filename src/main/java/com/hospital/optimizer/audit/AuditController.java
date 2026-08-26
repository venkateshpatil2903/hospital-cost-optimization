package com.hospital.optimizer.audit;

import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.*;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;

@Controller
@RequestMapping("/admin/audit")
@PreAuthorize("hasRole('ADMIN')")
@RequiredArgsConstructor
public class AuditController {

    private final AuditLogRepository auditRepo;

    @GetMapping
    public String auditLog(
            @RequestParam(defaultValue = "0")  int page,
            @RequestParam(defaultValue = "50") int size,
            Model model) {

        Page<AuditLog> logs = auditRepo.findAllByOrderByCreatedAtDesc(
                PageRequest.of(page, size, Sort.by("createdAt").descending()));

        model.addAttribute("logs",        logs);
        model.addAttribute("currentPage", page);
        model.addAttribute("totalPages",  logs.getTotalPages());
        model.addAttribute("actions",     AuditLog.AuditAction.values());
        model.addAttribute("actionStats", auditRepo.countByAction());

        return "admin/audit-log";
    }
}
