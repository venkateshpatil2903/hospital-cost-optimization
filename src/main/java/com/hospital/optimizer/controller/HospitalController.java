package com.hospital.optimizer.controller;

import com.hospital.optimizer.entity.Hospital;
import com.hospital.optimizer.service.HospitalService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;

import java.util.*;
import java.util.stream.Collectors;

@Controller
@RequestMapping("/hospital")
@RequiredArgsConstructor
public class HospitalController {

    private final HospitalService hospitalService;

    @GetMapping("/compare")
    public String comparePage(
            @RequestParam(required = false) Long id1,
            @RequestParam(required = false) Long id2,
            @RequestParam(required = false) Long id3,
            @RequestParam(required = false) Long id4,
            Model model) {

        model.addAttribute("allHospitals", hospitalService.getAllActive());

        List<Long> ids = Arrays.asList(id1, id2, id3, id4).stream()
                .filter(Objects::nonNull).collect(Collectors.toList());
        model.addAttribute("selectedIds", ids);

        if (!ids.isEmpty()) {
            List<Hospital> compared = ids.stream()
                    .map(hospitalService::getById).collect(Collectors.toList());
            model.addAttribute("comparedHospitals", compared);
        }

        return "hospital/compare";
    }

    @GetMapping("/{id}")
    public String hospitalDetail(@PathVariable Long id, Model model) {
        model.addAttribute("hospital",           hospitalService.getById(id));
        model.addAttribute("treatments",         hospitalService.getTreatments(id));
        model.addAttribute("insuranceProviders", hospitalService.getInsuranceProviders(id));
        return "hospital/detail";
    }
}
