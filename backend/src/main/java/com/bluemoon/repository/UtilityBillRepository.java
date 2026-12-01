package com.bluemoon.repository;

import com.bluemoon.entity.UtilityBillEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface UtilityBillRepository extends JpaRepository<UtilityBillEntity, Integer> {

    List<UtilityBillEntity> findByHouseholdId(Integer householdId);

    boolean existsByHouseholdIdAndServiceTypeAndBillingMonthAndBillingYear(Integer householdId,
                                                                          String serviceType,
                                                                          Integer billingMonth,
                                                                          Integer billingYear);

    @Query("""
            SELECT b FROM UtilityBillEntity b
            WHERE (:householdId IS NULL OR b.householdId = :householdId)
              AND (:month IS NULL OR b.billingMonth = :month)
              AND (:year IS NULL OR b.billingYear = :year)
              AND (:status IS NULL OR b.paymentStatus = :status)
            ORDER BY b.billingYear DESC, b.billingMonth DESC, b.id DESC
            """)
    List<UtilityBillEntity> search(@Param("householdId") Integer householdId,
                                   @Param("month") Integer month,
                                   @Param("year") Integer year,
                                   @Param("status") String status);
}