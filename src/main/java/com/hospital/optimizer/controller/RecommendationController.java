package com.hospital.optimizer.controller;

import com.hospital.optimizer.entity.RecommendationHistory;
import com.hospital.optimizer.service.HospitalService;
import com.hospital.optimizer.service.RecommendationService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.security.Principal;
import java.util.*;

@Controller
@RequestMapping("/recommendation")
@RequiredArgsConstructor
public class RecommendationController {

    private final RecommendationService recommendationService;
    private final HospitalService       hospitalService;

    @GetMapping("/results")
    public String results(Model model) {
        if (!model.containsAttribute("recommendationResponse"))
            return "redirect:/patient/form";
        return "recommendation/results";
    }

    @GetMapping("/history")
    public String history(Model model, Principal principal) {
        model.addAttribute("history",
                recommendationService.getUserHistory(principal.getName()));
        return "recommendation/history";
    }

    @GetMapping("/session/{patientDetailsId}")
    public String sessionDetail(@PathVariable Long patientDetailsId, Model model) {
        List<RecommendationHistory> session =
                recommendationService.getSessionHistory(patientDetailsId);

        if (session.isEmpty()) return "redirect:/recommendation/history";

        double avgScore = session.stream()
                .mapToDouble(h -> h.getOverallScore() != null ? h.getOverallScore() : 0)
                .average().orElse(0);

        BigDecimal minCost = session.stream()
                .map(RecommendationHistory::getEstimatedCost)
                .filter(Objects::nonNull)
                .min(Comparator.naturalOrder())
                .orElse(BigDecimal.ZERO);

        model.addAttribute("sessionHistory", session);
        model.addAttribute("bestHospital",   session.get(0));
        model.addAttribute("avgScore",       Math.round(avgScore * 10.0) / 10.0);
        model.addAttribute("minCost",        minCost);
        model.addAttribute("treatmentName",  session.get(0).getTreatmentName());
        return "recommendation/session-detail";
    }

    @GetMapping("/cost-analysis")
    public String costAnalysis(
            @RequestParam(required = false) String treatment,
            @RequestParam(required = false) String city,
            Model model) {
        model.addAttribute("treatments",        hospitalService.getAllTreatmentNames());
        model.addAttribute("cities",            hospitalService.getAllCities());
        model.addAttribute("selectedTreatment", treatment);
        model.addAttribute("selectedCity",      city);
        return "recommendation/cost-analysis";
    }
}
