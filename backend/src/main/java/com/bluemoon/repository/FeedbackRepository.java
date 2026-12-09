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
import java.util.List;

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

    /** Mỗi dòng là {status, count}; bỏ qua phản ánh đã gộp vào phản ánh khác. */
    @Query("""
            select f.status, count(f) from FeedbackEntity f
            where f.createdAt >= :from and f.createdAt < :to and f.mergedIntoId is null
            group by f.status
            """)
    List<Object[]> countByStatusBetween(@Param("from") LocalDateTime from, @Param("to") LocalDateTime to);
}
