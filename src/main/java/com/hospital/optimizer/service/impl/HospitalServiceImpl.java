package com.hospital.optimizer.service.impl;

import com.hospital.optimizer.entity.*;
import com.hospital.optimizer.repository.*;
import com.hospital.optimizer.service.HospitalService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class HospitalServiceImpl implements HospitalService {

    private final HospitalRepository       hospitalRepo;
    private final HospitalTreatmentRepository htRepo;
    private final InsuranceProviderRepository insuranceRepo;
    private final TreatmentRepository       treatmentRepo;

    @Override public List<Hospital> getAllActive()          { return hospitalRepo.findByIsActiveTrue(); }
    @Override public List<Hospital> getByCity(String city) { return hospitalRepo.findByCityIgnoreCaseAndIsActiveTrue(city); }
    @Override public Hospital       getById(Long id)       {
        return hospitalRepo.findById(id).orElseThrow(() -> new RuntimeException("Hospital not found: " + id));
    }
    @Override public List<HospitalTreatment>  getTreatments(Long id)         { return htRepo.findByHospitalId(id); }
    @Override public List<InsuranceProvider>  getInsuranceProviders(Long id) { return insuranceRepo.findByHospitalId(id); }
    @Override public List<String>             getAllInsuranceProviders()      { return insuranceRepo.findAllActiveProviderNames(); }
    @Override public List<String>             getAllCities()                  { return hospitalRepo.findAllActiveCities(); }
    @Override public List<String>             getAllTreatmentNames() {
        return treatmentRepo.findAll().stream().map(Treatment::getName).sorted().collect(Collectors.toList());
    }
    @Override @Transactional
    public Hospital save(Hospital hospital) { return hospitalRepo.save(hospital); }
}
