package com.bluemoon.repository;

import com.bluemoon.entity.PaymentEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface PaymentRepository extends JpaRepository<PaymentEntity, Integer> {

    List<PaymentEntity> findByHouseholdId(Integer householdId);

    boolean existsByHouseholdId(Integer householdId);

    List<PaymentEntity> findByFeeId(Integer feeId);

    boolean existsByFeeId(Integer feeId);

    @Query("""
            SELECT p FROM PaymentEntity p
            WHERE (:feeId IS NULL OR p.feeId = :feeId)
              AND (:householdId IS NULL OR p.householdId = :householdId)
              AND (:status IS NULL OR p.status = :status)
            ORDER BY p.id
            """)
    List<PaymentEntity> search(@Param("feeId") Integer feeId,
                               @Param("householdId") Integer householdId,
                               @Param("status") String status);
}