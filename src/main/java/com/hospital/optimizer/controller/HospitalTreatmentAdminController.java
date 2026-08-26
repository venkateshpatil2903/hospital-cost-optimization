// ============================================================
// HOSPITAL TREATMENT ADMIN CONTROLLER
// Manages costs, success rates, and treatment assignments
// Package: com.hospital.optimizer.controller
// ============================================================

package com.hospital.optimizer.controller;

import com.hospital.optimizer.entity.*;
import com.hospital.optimizer.repository.*;
import com.hospital.optimizer.service.HospitalService;
import lombok.*;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.math.BigDecimal;
import java.util.List;

@Controller
@RequestMapping("/admin/hospital-treatments")
@PreAuthorize("hasRole('ADMIN')")
@RequiredArgsConstructor
@Slf4j
public class HospitalTreatmentAdminController {

    private final HospitalTreatmentRepository htRepo;
    private final HospitalService hospitalService;
    private final TreatmentRepository treatmentRepo;
    private final InsuranceProviderRepository insuranceRepo;

    // ── List all treatment-hospital mappings ──────────────────
    @GetMapping
    public String listAll(Model model) {
        model.addAttribute("entries", htRepo.findAll());
        return "admin/hospital-treatments";
    }

    // ── Assignments for one hospital ──────────────────────────
    @GetMapping("/hospital/{hospitalId}")
    public String listByHospital(@PathVariable Long hospitalId, Model model) {
        Hospital hospital = hospitalService.getById(hospitalId);
        List<HospitalTreatment> entries = htRepo.findByHospitalId(hospitalId);
        List<Treatment> allTreatments = treatmentRepo.findAll();

        model.addAttribute("hospital", hospital);
        model.addAttribute("entries", entries);
        model.addAttribute("allTreatments", allTreatments);
        model.addAttribute("newEntry", new HospitalTreatmentForm());
        return "admin/hospital-treatment-form";
    }

    // ── Add treatment to hospital ─────────────────────────────
    @PostMapping("/hospital/{hospitalId}/add")
    public String addTreatment(@PathVariable Long hospitalId,
                                @ModelAttribute HospitalTreatmentForm form,
                                RedirectAttributes redirectAttrs) {
        try {
            Hospital hospital = hospitalService.getById(hospitalId);
            Treatment treatment = treatmentRepo.findById(form.getTreatmentId())
                    .orElseThrow(() -> new RuntimeException("Treatment not found"));

            HospitalTreatment ht = HospitalTreatment.builder()
                    .hospital(hospital)
                    .treatment(treatment)
                    .cost(form.getCost())
                    .successRate(form.getSuccessRate())
                    .avgDurationDays(form.getAvgDurationDays())
                    .availableSlots(form.getAvailableSlots())
                    .build();

            htRepo.save(ht);
            log.info("Added treatment {} to hospital {}", treatment.getName(), hospital.getName());
            redirectAttrs.addFlashAttribute("successMsg",
                    "Treatment '" + treatment.getName() + "' added successfully.");
        } catch (Exception e) {
            log.error("Failed to add treatment: {}", e.getMessage());
            redirectAttrs.addFlashAttribute("errorMsg", "Failed: " + e.getMessage());
        }
        return "redirect:/admin/hospital-treatments/hospital/" + hospitalId;
    }

    // ── Edit existing treatment cost/success ──────────────────
    @GetMapping("/{id}/edit")
    public String editForm(@PathVariable Long id, Model model) {
        HospitalTreatment ht = htRepo.findById(id)
                .orElseThrow(() -> new RuntimeException("Entry not found: " + id));
        model.addAttribute("entry", ht);
        model.addAttribute("form", HospitalTreatmentForm.from(ht));
        return "admin/hospital-treatment-edit";
    }

    @PostMapping("/{id}/update")
    public String update(@PathVariable Long id,
                          @ModelAttribute HospitalTreatmentForm form,
                          RedirectAttributes redirectAttrs) {
        HospitalTreatment ht = htRepo.findById(id)
                .orElseThrow(() -> new RuntimeException("Entry not found: " + id));

        ht.setCost(form.getCost());
        ht.setSuccessRate(form.getSuccessRate());
        ht.setAvgDurationDays(form.getAvgDurationDays());
        ht.setAvailableSlots(form.getAvailableSlots());
        htRepo.save(ht);

        redirectAttrs.addFlashAttribute("successMsg", "Treatment updated successfully.");
        return "redirect:/admin/hospital-treatments/hospital/" + ht.getHospital().getId();
    }

    @GetMapping("/{id}/delete")
    public String delete(@PathVariable Long id, RedirectAttributes redirectAttrs) {
        HospitalTreatment ht = htRepo.findById(id)
                .orElseThrow(() -> new RuntimeException("Entry not found: " + id));
        Long hospitalId = ht.getHospital().getId();
        htRepo.delete(ht);
        redirectAttrs.addFlashAttribute("successMsg", "Treatment entry removed.");
        return "redirect:/admin/hospital-treatments/hospital/" + hospitalId;
    }

    // ── Insurance provider management ─────────────────────────
    @PostMapping("/hospital/{hospitalId}/insurance/add")
    public String addInsurance(@PathVariable Long hospitalId,
                                @RequestParam String providerName,
                                @RequestParam Double coveragePercent,
                                RedirectAttributes redirectAttrs) {
        Hospital hospital = hospitalService.getById(hospitalId);
        InsuranceProvider ip = InsuranceProvider.builder()
                .hospital(hospital)
                .providerName(providerName.trim())
                .coveragePercent(coveragePercent)
                .isActive(true)
                .build();
        insuranceRepo.save(ip);
        redirectAttrs.addFlashAttribute("successMsg",
                "Insurance provider '" + providerName + "' added.");
        return "redirect:/admin/hospital-treatments/hospital/" + hospitalId;
    }

    @GetMapping("/insurance/{id}/delete")
    public String deleteInsurance(@PathVariable Long id, RedirectAttributes redirectAttrs) {
        InsuranceProvider ip = insuranceRepo.findById(id)
                .orElseThrow(() -> new RuntimeException("Insurance not found: " + id));
        Long hospitalId = ip.getHospital().getId();
        insuranceRepo.delete(ip);
        redirectAttrs.addFlashAttribute("successMsg", "Insurance provider removed.");
        return "redirect:/admin/hospital-treatments/hospital/" + hospitalId;
    }

    // ── Form backing object ───────────────────────────────────
    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    public static class HospitalTreatmentForm {
        private Long treatmentId;
        private BigDecimal cost;
        private Double successRate;
        private Integer avgDurationDays;
        private Integer availableSlots;

        static HospitalTreatmentForm from(HospitalTreatment ht) {
            HospitalTreatmentForm f = new HospitalTreatmentForm();
            f.setTreatmentId(ht.getTreatment().getId());
            f.setCost(ht.getCost());
            f.setSuccessRate(ht.getSuccessRate());
            f.setAvgDurationDays(ht.getAvgDurationDays());
            f.setAvailableSlots(ht.getAvailableSlots());
            return f;
        }
    }
}
