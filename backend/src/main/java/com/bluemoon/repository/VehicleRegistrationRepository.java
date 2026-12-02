package com.bluemoon.repository;

import com.bluemoon.entity.VehicleRegistrationEntity;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface VehicleRegistrationRepository extends JpaRepository<VehicleRegistrationEntity, Integer> {

    Page<VehicleRegistrationEntity> findByStatus(VehicleRegistrationEntity.Status status, Pageable pageable);

    Page<VehicleRegistrationEntity> findByHouseholdId(Integer householdId, Pageable pageable);

    boolean existsByLicensePlateAndStatus(String licensePlate, VehicleRegistrationEntity.Status status);
}
