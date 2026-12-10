package com.bluemoon.repository;

import com.bluemoon.entity.ParkingCardEntity;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface ParkingCardRepository extends JpaRepository<ParkingCardEntity, Integer> {

    @Query("""
            select c from ParkingCardEntity c
            where (:status is null or c.status = :status)
              and (:vehicleId is null or c.vehicleId = :vehicleId)
            order by c.createdAt desc, c.id desc
            """)
    Page<ParkingCardEntity> search(@Param("status") ParkingCardEntity.Status status,
                                   @Param("vehicleId") Integer vehicleId,
                                   Pageable pageable);

    @Query("""
            select c from ParkingCardEntity c
            where c.vehicleId in (select v.id from VehicleEntity v where v.householdId = :householdId)
              and (:status is null or c.status = :status)
            order by c.createdAt desc, c.id desc
            """)
    Page<ParkingCardEntity> searchByHousehold(@Param("householdId") Integer householdId,
                                              @Param("status") ParkingCardEntity.Status status,
                                              Pageable pageable);

    List<ParkingCardEntity> findByVehicleId(Integer vehicleId);

    Optional<ParkingCardEntity> findByCardCode(String cardCode);

    boolean existsByCardCode(String cardCode);

    Optional<ParkingCardEntity> findFirstByVehicleIdAndStatus(Integer vehicleId, ParkingCardEntity.Status status);
}
