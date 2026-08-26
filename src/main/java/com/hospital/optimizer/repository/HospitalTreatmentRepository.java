package com.hospital.optimizer.repository;

import com.hospital.optimizer.entity.HospitalTreatment;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import java.math.BigDecimal;
import java.util.List;

@Repository
public interface HospitalTreatmentRepository extends JpaRepository<HospitalTreatment, Long> {

    @Query("""
        SELECT ht FROM HospitalTreatment ht
        JOIN ht.hospital h JOIN ht.treatment t
        WHERE LOWER(t.name) LIKE LOWER(CONCAT('%',:name,'%'))
        AND LOWER(h.city) = LOWER(:city)
        AND h.isActive = true
        ORDER BY ht.cost ASC
        """)
    List<HospitalTreatment> findByTreatmentAndCity(
            @Param("name") String treatmentName, @Param("city") String city);

    @Query("""
        SELECT ht FROM HospitalTreatment ht
        JOIN ht.hospital h JOIN ht.treatment t
        WHERE LOWER(t.name) LIKE LOWER(CONCAT('%',:name,'%'))
        AND h.isActive = true
        """)
    List<HospitalTreatment> findByTreatmentName(@Param("name") String treatmentName);

    List<HospitalTreatment> findByHospitalId(Long hospitalId);

    @Query("""
        SELECT ht FROM HospitalTreatment ht
        WHERE ht.cost BETWEEN :min AND :max
        AND LOWER(ht.treatment.name) LIKE LOWER(CONCAT('%',:name,'%'))
        AND ht.hospital.isActive = true
        """)
    List<HospitalTreatment> findByTreatmentAndCostRange(
            @Param("name") String name,
            @Param("min") BigDecimal min,
            @Param("max") BigDecimal max);

    @Query("""
        SELECT t.name, AVG(ht.cost), AVG(ht.successRate)
        FROM HospitalTreatment ht JOIN ht.treatment t
        GROUP BY t.name ORDER BY AVG(ht.cost) ASC
        """)
    List<Object[]> findAvgCostAndSuccessPerTreatment();
}
