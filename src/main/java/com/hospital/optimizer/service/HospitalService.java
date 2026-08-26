package com.hospital.optimizer.service;

import com.hospital.optimizer.entity.*;
import java.util.List;

public interface HospitalService {
    List<Hospital> getAllActive();
    List<Hospital> getByCity(String city);
    Hospital       getById(Long id);
    List<HospitalTreatment>  getTreatments(Long hospitalId);
    List<InsuranceProvider>  getInsuranceProviders(Long hospitalId);
    List<String>             getAllInsuranceProviders();
    List<String>             getAllCities();
    List<String>             getAllTreatmentNames();
    Hospital save(Hospital hospital);
}
