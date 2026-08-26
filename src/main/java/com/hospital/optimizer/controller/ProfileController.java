// ============================================================
// USER PROFILE CONTROLLER
// Package: com.hospital.optimizer.controller
// ============================================================

package com.hospital.optimizer.controller;

import com.hospital.optimizer.entity.User;
import com.hospital.optimizer.repository.UserRepository;
import com.hospital.optimizer.service.RecommendationService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import lombok.*;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.security.Principal;

@Controller
@RequestMapping("/profile")
@RequiredArgsConstructor
@Slf4j
public class ProfileController {

    private final UserRepository userRepo;
    private final PasswordEncoder passwordEncoder;
    private final RecommendationService recommendationService;

    // ── GET /profile ──────────────────────────────────────────
    @GetMapping
    public String profilePage(Model model, Principal principal) {
        User user = userRepo.findByUsername(principal.getName())
                .orElseThrow(() -> new RuntimeException("User not found"));

        long totalSearches = recommendationService.countByUser(principal.getName());

        model.addAttribute("user", user);
        model.addAttribute("totalSearches", totalSearches);
        model.addAttribute("passwordForm", new PasswordChangeForm());
        return "profile/index";
    }

    // ── POST /profile/change-password ─────────────────────────
    @PostMapping("/change-password")
    public String changePassword(
            @Valid @ModelAttribute("passwordForm") PasswordChangeForm form,
            BindingResult result,
            Principal principal,
            Model model,
            RedirectAttributes redirectAttrs) {

        User user = userRepo.findByUsername(principal.getName())
                .orElseThrow(() -> new RuntimeException("User not found"));

        // Validate current password
        if (!passwordEncoder.matches(form.getCurrentPassword(), user.getPassword())) {
            result.rejectValue("currentPassword", "error.password", "Current password is incorrect.");
        }

        // Validate new password match
        if (!form.getNewPassword().equals(form.getConfirmPassword())) {
            result.rejectValue("confirmPassword", "error.password", "Passwords do not match.");
        }

        if (result.hasErrors()) {
            long totalSearches = recommendationService.countByUser(principal.getName());
            model.addAttribute("user", user);
            model.addAttribute("totalSearches", totalSearches);
            model.addAttribute("activeTab", "security");
            return "profile/index";
        }

        user.setPassword(passwordEncoder.encode(form.getNewPassword()));
        userRepo.save(user);
        log.info("Password changed for user: {}", principal.getName());

        redirectAttrs.addFlashAttribute("successMsg", "Password changed successfully.");
        return "redirect:/profile";
    }

    // ── POST /profile/update-email ────────────────────────────
    @PostMapping("/update-email")
    public String updateEmail(
            @RequestParam @Email String email,
            Principal principal,
            RedirectAttributes redirectAttrs) {

        User user = userRepo.findByUsername(principal.getName())
                .orElseThrow(() -> new RuntimeException("User not found"));

        if (userRepo.existsByEmail(email) && !email.equals(user.getEmail())) {
            redirectAttrs.addFlashAttribute("errorMsg", "Email already in use by another account.");
            return "redirect:/profile";
        }

        user.setEmail(email);
        userRepo.save(user);
        log.info("Email updated for user: {}", principal.getName());

        redirectAttrs.addFlashAttribute("successMsg", "Email updated successfully.");
        return "redirect:/profile";
    }

    // ── Password change form DTO ──────────────────────────────
    @Data
    @NoArgsConstructor
    public static class PasswordChangeForm {
        @NotBlank(message = "Current password is required")
        private String currentPassword;

        @NotBlank(message = "New password is required")
        @Size(min = 6, max = 100, message = "Password must be 6–100 characters")
        private String newPassword;

        @NotBlank(message = "Please confirm your new password")
        private String confirmPassword;
    }
}
