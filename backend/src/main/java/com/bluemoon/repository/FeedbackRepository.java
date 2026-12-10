package com.bluemoon.repository;

import com.bluemoon.entity.FeedbackEntity;
import com.bluemoon.enums.FeedbackCategory;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;

@Repository
public interface FeedbackRepository extends JpaRepository<FeedbackEntity, Integer> {

    @Query("""
            select f from FeedbackEntity f
            where (:status is null or f.status = :status)
              and (:category is null or f.category = :category)
              and (:from is null or f.createdAt >= :from)
              and (:to is null or f.createdAt < :to)
            order by f.createdAt desc, f.id desc
            """)
    Page<FeedbackEntity> search(@Param("status") FeedbackEntity.Status status,
                                @Param("category") FeedbackCategory category,
                                @Param("from") LocalDateTime from,
                                @Param("to") LocalDateTime to,
                                Pageable pageable);

    @Query("""
            select f from FeedbackEntity f
            where f.residentId = :residentId
              and (:status is null or f.status = :status)
              and (:category is null or f.category = :category)
            order by f.createdAt desc, f.id desc
            """)
    Page<FeedbackEntity> searchByResident(@Param("residentId") Integer residentId,
                                          @Param("status") FeedbackEntity.Status status,
                                          @Param("category") FeedbackCategory category,
                                          Pageable pageable);
}
