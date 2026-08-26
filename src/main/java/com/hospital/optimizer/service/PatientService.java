package com.hospital.optimizer.service;

import com.hospital.optimizer.entity.PatientDetails;
import java.util.List;

public interface PatientService {
    PatientDetails save(PatientDetails patient);
    List<PatientDetails> getByUser(String username);
    PatientDetails getById(Long id);
}
