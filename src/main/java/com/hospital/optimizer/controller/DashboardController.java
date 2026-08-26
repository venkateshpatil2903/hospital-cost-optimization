package com.hospital.optimizer.controller;

import com.hospital.optimizer.entity.RecommendationHistory;
import com.hospital.optimizer.repository.RecommendationHistoryRepository;
import com.hospital.optimizer.repository.UserRepository;
import com.hospital.optimizer.service.HospitalService;
import com.hospital.optimizer.service.RecommendationService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;

import java.security.Principal;
import java.util.List;

@Controller
@RequestMapping("/dashboard")
@RequiredArgsConstructor
public class DashboardController {

    private final RecommendationService          recommendationService;
    private final HospitalService                hospitalService;
    private final RecommendationHistoryRepository historyRepo;
    private final UserRepository                 userRepo;

    @GetMapping
    public String dashboard(Model model, Principal principal) {
        String username = principal.getName();

        List<RecommendationHistory> history =
                recommendationService.getUserHistory(username);

        long totalSearches   = history.size();
        long uniqueHospitals = history.stream()
                .map(h -> h.getHospital().getId()).distinct().count();

        double avgScore = history.stream()
                .mapToDouble(h -> h.getOverallScore() != null ? h.getOverallScore() : 0)
                .average().orElse(0);

        var topHospitals = historyRepo.findMostRecommendedHospitals(PageRequest.of(0, 5));

        model.addAttribute("recentHistory",        history.stream().limit(8).toList());
        model.addAttribute("totalRecommendations", totalSearches);
        model.addAttribute("uniqueHospitals",      uniqueHospitals);
        model.addAttribute("avgScore",             Math.round(avgScore * 10.0) / 10.0);
        model.addAttribute("topHospitals",         topHospitals);
        model.addAttribute("username",             username);

        return "dashboard/index";
    }
}
