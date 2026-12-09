package com.bluemoon.repository;

import com.bluemoon.entity.VehicleRegistrationEntity;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

@Repository
public interface VehicleRegistrationRepository extends JpaRepository<VehicleRegistrationEntity, Integer> {

    @Query("""
            select r from VehicleRegistrationEntity r
            where (:status is null or r.status = :status)
              and (:householdId is null or r.householdId = :householdId)
            order by r.createdAt desc, r.id desc
            """)
    Page<VehicleRegistrationEntity> search(@Param("status") VehicleRegistrationEntity.Status status,
                                           @Param("householdId") Integer householdId,
                                           Pageable pageable);

    boolean existsByLicensePlateAndStatus(String licensePlate, VehicleRegistrationEntity.Status status);
}
