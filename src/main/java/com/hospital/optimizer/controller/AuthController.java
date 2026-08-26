package com.hospital.optimizer.controller;

import com.hospital.optimizer.audit.AuditLog;
import com.hospital.optimizer.audit.AuditService;
import com.hospital.optimizer.dto.UserRegistrationDTO;
import com.hospital.optimizer.service.EmailNotificationService;
import com.hospital.optimizer.service.UserService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequestMapping("/auth")
@RequiredArgsConstructor
public class AuthController {

    private final UserService             userService;
    private final EmailNotificationService emailService;
    private final AuditService            auditService;

    @GetMapping("/login")
    public String loginPage(
            @RequestParam(required = false) String error,
            @RequestParam(required = false) String logout,
            Model model) {
        if (error  != null) model.addAttribute("errorMsg",  "Invalid username or password.");
        if (logout != null) model.addAttribute("logoutMsg", "You have been logged out.");
        return "auth/login";
    }

    @GetMapping("/register")
    public String registerPage(Model model) {
        model.addAttribute("userDto", new UserRegistrationDTO());
        return "auth/register";
    }

    @PostMapping("/register")
    public String register(
            @Valid @ModelAttribute("userDto") UserRegistrationDTO dto,
            BindingResult result,
            HttpServletRequest request,
            RedirectAttributes redirectAttrs) {

        if (result.hasErrors()) return "auth/register";

        try {
            var user = userService.register(dto);
            emailService.sendWelcomeEmail(user.getEmail(), user.getUsername());
            auditService.log(dto.getUsername(), AuditLog.AuditAction.USER_REGISTER,
                    "New registration", request);
            redirectAttrs.addFlashAttribute("successMsg",
                    "Account created! Please sign in.");
            return "redirect:/auth/login";
        } catch (IllegalArgumentException e) {
            result.rejectValue("username", "error.user", e.getMessage());
            return "auth/register";
        }
    }
}
