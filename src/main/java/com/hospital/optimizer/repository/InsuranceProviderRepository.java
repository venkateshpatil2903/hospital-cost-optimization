package com.hospital.optimizer.repository;

import com.hospital.optimizer.entity.InsuranceProvider;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import java.util.*;

@Repository
public interface InsuranceProviderRepository extends JpaRepository<InsuranceProvider, Long> {

    @Query("""
        SELECT ip FROM InsuranceProvider ip
        WHERE ip.hospital.id = :hospitalId
        AND LOWER(ip.providerName) = LOWER(:name)
        AND ip.isActive = true
        """)
    Optional<InsuranceProvider> findByHospitalAndProvider(
            @Param("hospitalId") Long hospitalId, @Param("name") String providerName);

    List<InsuranceProvider> findByHospitalId(Long hospitalId);

    @Query("SELECT DISTINCT ip.providerName FROM InsuranceProvider ip WHERE ip.isActive = true ORDER BY ip.providerName")
    List<String> findAllActiveProviderNames();
}
