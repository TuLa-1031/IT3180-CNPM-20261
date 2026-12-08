package com.bluemoon.repository;

import com.bluemoon.entity.NotificationEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface NotificationRepository extends JpaRepository<NotificationEntity, Integer> {

    List<NotificationEntity> findByUserIdOrderByCreatedAtDescIdDesc(Integer userId);

    Optional<NotificationEntity> findByIdAndUserId(Integer id, Integer userId);

    boolean existsByUserIdAndTypeAndLink(Integer userId, String type, String link);

    long countByUserIdAndIsReadFalse(Integer userId);

    @Modifying
    @Query("""
            UPDATE NotificationEntity n
            SET n.isRead = true
            WHERE n.userId = :userId AND n.isRead = false
            """)
    int markAllRead(@Param("userId") Integer userId);
}
