package com.hospital.optimizer.controller;

import com.hospital.optimizer.dto.PatientRequestDTO;
import com.hospital.optimizer.dto.RecommendationResponseDTO;
import com.hospital.optimizer.service.HospitalService;
import com.hospital.optimizer.service.RecommendationService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.security.Principal;

@Controller
@RequestMapping("/patient")
@RequiredArgsConstructor
public class PatientController {

    private final HospitalService       hospitalService;
    private final RecommendationService recommendationService;

    @GetMapping("/form")
    public String patientForm(Model model) {
        model.addAttribute("request",            new PatientRequestDTO());
        model.addAttribute("insuranceProviders", hospitalService.getAllInsuranceProviders());
        model.addAttribute("cities",             hospitalService.getAllCities());
        model.addAttribute("treatments",         hospitalService.getAllTreatmentNames());
        return "patient/form";
    }

    @PostMapping("/recommend")
    public String recommend(
            @Valid @ModelAttribute("request") PatientRequestDTO request,
            BindingResult result,
            Model model,
            Principal principal,
            RedirectAttributes redirectAttrs) {

        if (result.hasErrors()) {
            model.addAttribute("insuranceProviders", hospitalService.getAllInsuranceProviders());
            model.addAttribute("cities",    hospitalService.getAllCities());
            model.addAttribute("treatments",hospitalService.getAllTreatmentNames());
            return "patient/form";
        }

        RecommendationResponseDTO response =
                recommendationService.recommend(request, principal.getName());

        redirectAttrs.addFlashAttribute("recommendationResponse", response);
        return "redirect:/recommendation/results";
    }
}
