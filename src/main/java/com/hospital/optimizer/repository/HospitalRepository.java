package com.hospital.optimizer.repository;

import com.hospital.optimizer.entity.Hospital;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.*;
import org.springframework.stereotype.Repository;
import java.util.List;

@Repository
public interface HospitalRepository extends JpaRepository<Hospital, Long> {

    List<Hospital> findByCityIgnoreCaseAndIsActiveTrue(String city);
    List<Hospital> findByIsActiveTrue();
    List<Hospital> findByNameContainingIgnoreCase(String name);

    @Query("SELECT DISTINCT h.city FROM Hospital h WHERE h.isActive = true ORDER BY h.city")
    List<String> findAllActiveCities();

    @Query("SELECT h FROM Hospital h WHERE h.isActive = true ORDER BY h.qualityRating DESC")
    List<Hospital> findTopRatedHospitals(Pageable pageable);

    @Query("SELECT COUNT(h) FROM Hospital h WHERE h.isActive = true")
    long countActiveHospitals();
}
