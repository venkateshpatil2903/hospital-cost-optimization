package com.hospital.optimizer.controller;

import com.hospital.optimizer.entity.*;
import com.hospital.optimizer.repository.*;
import com.hospital.optimizer.service.HospitalService;
import com.hospital.optimizer.service.UserService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequestMapping("/admin")
@PreAuthorize("hasRole('ADMIN')")
@RequiredArgsConstructor
public class AdminController {

    private final HospitalService                hospitalService;
    private final UserService                    userService;
    private final RecommendationHistoryRepository historyRepo;
    private final HospitalRepository             hospitalRepo;
    private final TreatmentRepository            treatmentRepo;

    @GetMapping
    public String adminDashboard(Model model) {
        model.addAttribute("totalHospitals",       hospitalRepo.countActiveHospitals());
        model.addAttribute("totalUsers",           userService.countUsers());
        model.addAttribute("totalRecommendations", historyRepo.count());
        model.addAttribute("topHospitals",
                historyRepo.findMostRecommendedHospitals(PageRequest.of(0, 5)));
        return "admin/dashboard";
    }

    @GetMapping("/hospitals")
    public String listHospitals(Model model) {
        model.addAttribute("hospitals", hospitalService.getAllActive());
        return "admin/hospitals";
    }

    @GetMapping("/hospitals/new")
    public String newHospitalForm(Model model) {
        model.addAttribute("hospital", new Hospital());
        return "admin/hospital-form";
    }

    @PostMapping("/hospitals/save")
    public String saveHospital(@ModelAttribute Hospital hospital,
                                RedirectAttributes redirectAttrs) {
        hospitalService.save(hospital);
        redirectAttrs.addFlashAttribute("successMsg", "Hospital saved successfully.");
        return "redirect:/admin/hospitals";
    }

    @GetMapping("/hospitals/{id}/edit")
    public String editHospital(@PathVariable Long id, Model model) {
        model.addAttribute("hospital", hospitalService.getById(id));
        return "admin/hospital-form";
    }

    @GetMapping("/hospitals/{id}/delete")
    public String deleteHospital(@PathVariable Long id, RedirectAttributes redirectAttrs) {
        Hospital h = hospitalService.getById(id);
        h.setIsActive(false);
        hospitalService.save(h);
        redirectAttrs.addFlashAttribute("successMsg", "Hospital deactivated.");
        return "redirect:/admin/hospitals";
    }

    @GetMapping("/users")
    public String listUsers(Model model) {
        model.addAttribute("users", userService.getAllUsers());
        return "admin/users";
    }

    @GetMapping("/treatments")
    public String listTreatments(Model model) {
        model.addAttribute("treatments", treatmentRepo.findAll());
        model.addAttribute("newTreatment", new Treatment());
        return "admin/treatments";
    }

    @PostMapping("/treatments/save")
    public String saveTreatment(@ModelAttribute Treatment treatment,
                                 RedirectAttributes redirectAttrs) {
        treatmentRepo.save(treatment);
        redirectAttrs.addFlashAttribute("successMsg", "Treatment saved.");
        return "redirect:/admin/treatments";
    }
}
