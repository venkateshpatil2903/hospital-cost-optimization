package com.hospital.optimizer.repository;

import com.hospital.optimizer.entity.Treatment;
import org.springframework.data.jpa.repository.*;
import org.springframework.stereotype.Repository;
import java.util.*;

@Repository
public interface TreatmentRepository extends JpaRepository<Treatment, Long> {
    Optional<Treatment> findByNameIgnoreCase(String name);
    List<Treatment> findByCategoryIgnoreCase(String category);

    @Query("SELECT DISTINCT t.category FROM Treatment t ORDER BY t.category")
    List<String> findAllCategories();
}
