package com.hospital.optimizer.repository;

import com.hospital.optimizer.entity.RecommendationHistory;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import java.time.LocalDateTime;
import java.util.List;

@Repository
public interface RecommendationHistoryRepository extends JpaRepository<RecommendationHistory, Long> {

    List<RecommendationHistory> findByUserIdOrderByCreatedAtDesc(Long userId);
    List<RecommendationHistory> findByPatientDetailsIdOrderByRank(Long patientDetailsId);
    long countByUserId(Long userId);

    @Query("SELECT rh FROM RecommendationHistory rh WHERE rh.user.id = :userId ORDER BY rh.createdAt DESC")
    List<RecommendationHistory> findRecentByUserId(@Param("userId") Long userId, Pageable pageable);

    @Query("""
        SELECT rh.hospital.name, COUNT(rh) as cnt
        FROM RecommendationHistory rh
        GROUP BY rh.hospital.name ORDER BY cnt DESC
        """)
    List<Object[]> findMostRecommendedHospitals(Pageable pageable);

    @Query("""
        SELECT FUNCTION('DATE', rh.createdAt), COUNT(rh)
        FROM RecommendationHistory rh
        WHERE rh.user.id = :userId AND rh.createdAt >= :since
        GROUP BY FUNCTION('DATE', rh.createdAt)
        ORDER BY FUNCTION('DATE', rh.createdAt)
        """)
    List<Object[]> countRecommendationsPerDay(
            @Param("userId") Long userId, @Param("since") LocalDateTime since);
}
