package com.bluemoon.repository;

import com.bluemoon.entity.PaymentTransactionEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface PaymentTransactionRepository extends JpaRepository<PaymentTransactionEntity, Integer> {

    @Query("""
            SELECT t FROM PaymentTransactionEntity t
            WHERE (:paymentId IS NULL OR t.paymentId = :paymentId)
              AND (:status IS NULL OR t.status = :status)
            ORDER BY t.paidAt DESC, t.id DESC
            """)
    List<PaymentTransactionEntity> search(@Param("paymentId") Integer paymentId,
                                          @Param("status") String status);

    List<PaymentTransactionEntity> findByPaymentId(Integer paymentId);
}