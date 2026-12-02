package com.bluemoon.repository;

import com.bluemoon.entity.ParkingCardEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface ParkingCardRepository extends JpaRepository<ParkingCardEntity, Integer> {

    List<ParkingCardEntity> findByVehicleId(Integer vehicleId);

    Optional<ParkingCardEntity> findByCardCode(String cardCode);

    boolean existsByCardCode(String cardCode);
}
