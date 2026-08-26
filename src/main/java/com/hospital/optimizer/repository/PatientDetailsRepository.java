package com.hospital.optimizer.repository;

import com.hospital.optimizer.entity.PatientDetails;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import java.util.List;

@Repository
public interface PatientDetailsRepository extends JpaRepository<PatientDetails, Long> {
    List<PatientDetails> findByUserIdOrderByCreatedAtDesc(Long userId);
}
