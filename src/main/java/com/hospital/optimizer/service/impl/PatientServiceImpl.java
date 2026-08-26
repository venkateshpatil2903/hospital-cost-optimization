package com.hospital.optimizer.service.impl;

import com.hospital.optimizer.entity.PatientDetails;
import com.hospital.optimizer.repository.PatientDetailsRepository;
import com.hospital.optimizer.repository.UserRepository;
import com.hospital.optimizer.service.PatientService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
@RequiredArgsConstructor
public class PatientServiceImpl implements PatientService {

    private final PatientDetailsRepository patientRepo;
    private final UserRepository userRepo;

    @Override
    public PatientDetails save(PatientDetails patient) { return patientRepo.save(patient); }

    @Override
    public List<PatientDetails> getByUser(String username) {
        return userRepo.findByUsername(username)
                .map(u -> patientRepo.findByUserIdOrderByCreatedAtDesc(u.getId()))
                .orElse(List.of());
    }

    @Override
    public PatientDetails getById(Long id) {
        return patientRepo.findById(id)
                .orElseThrow(() -> new RuntimeException("PatientDetails not found: " + id));
    }
}
