package com.bluemoon.repository;

import com.bluemoon.entity.FeeEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface FeeRepository extends JpaRepository<FeeEntity, Integer> {

    Optional<FeeEntity> findByFeeCode(String feeCode);

    boolean existsByFeeCode(String feeCode);

    List<FeeEntity> findByStatus(String status);

    @Query("""
            SELECT f FROM FeeEntity f
            WHERE (:status IS NULL OR f.status = :status)
              AND (:year IS NULL OR f.billingYear = :year)
              AND (:month IS NULL OR f.billingMonth = :month)
            ORDER BY f.id
            """)
    List<FeeEntity> search(@Param("status") String status,
                           @Param("year") Integer year,
                           @Param("month") Integer month);
}