package com.bluemoon.repository;

import com.bluemoon.entity.ResidenceChangeEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface ResidenceChangeRepository extends JpaRepository<ResidenceChangeEntity, Integer> {

    List<ResidenceChangeEntity> findByResidentId(Integer residentId);

    List<ResidenceChangeEntity> findByHouseholdId(Integer householdId);

    boolean existsByResidentId(Integer residentId);

    @Query("""
            SELECT c FROM ResidenceChangeEntity c
            WHERE (:householdId IS NULL OR c.householdId = :householdId)
              AND (:changeType IS NULL OR c.changeType = :changeType)
              AND (:q IS NULL
                   OR LOWER(COALESCE(c.destinationOrOrigin, '')) LIKE LOWER(CONCAT('%', :q, '%'))
                   OR LOWER(COALESCE(c.reason, '')) LIKE LOWER(CONCAT('%', :q, '%'))
                   OR EXISTS (
                       SELECT r.id FROM ResidentEntity r
                       WHERE r.id = c.residentId
                         AND (LOWER(r.fullName) LIKE LOWER(CONCAT('%', :q, '%'))
                              OR LOWER(COALESCE(r.identityCard, '')) LIKE LOWER(CONCAT('%', :q, '%')))
                   )
                   OR EXISTS (
                       SELECT h.id FROM HouseholdEntity h
                       WHERE h.id = c.householdId
                         AND (LOWER(h.householdCode) LIKE LOWER(CONCAT('%', :q, '%'))
                              OR LOWER(h.apartmentNumber) LIKE LOWER(CONCAT('%', :q, '%')))
                   ))
            ORDER BY c.startDate DESC, c.id DESC
            """)
    List<ResidenceChangeEntity> search(
            @Param("householdId") Integer householdId,
            @Param("changeType") String changeType,
            @Param("q") String query
    );
}
