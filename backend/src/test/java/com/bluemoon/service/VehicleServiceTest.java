package com.bluemoon.service;

import com.bluemoon.dto.VehicleRequest;
import com.bluemoon.dto.VehicleResponse;
import com.bluemoon.entity.HouseholdEntity;
import com.bluemoon.entity.ParkingCardEntity;
import com.bluemoon.entity.VehicleEntity;
import com.bluemoon.entity.VehicleRegistrationEntity;
import com.bluemoon.exception.BusinessException;
import com.bluemoon.exception.ResourceNotFoundException;
import com.bluemoon.repository.HouseholdRepository;
import com.bluemoon.repository.ParkingCardRepository;
import com.bluemoon.repository.VehicleRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class VehicleServiceTest {

    @Mock private VehicleRepository vehicleRepository;
    @Mock private HouseholdRepository householdRepository;
    @Mock private ParkingCardRepository parkingCardRepository;

    private VehicleService service;
    private HouseholdEntity household;

    @BeforeEach
    void setUp() {
        service = new VehicleService(vehicleRepository, householdRepository, parkingCardRepository);
        household = new HouseholdEntity();
        household.setId(1);
        household.setHouseholdCode("BM-0601");
        household.setStatus("ACTIVE");
        when(householdRepository.findById(1)).thenReturn(Optional.of(household));
        when(vehicleRepository.save(any(VehicleEntity.class))).thenAnswer(inv -> {
            VehicleEntity v = inv.getArgument(0);
            if (v.getId() == null) {
                v.setId(20);
            }
            return v;
        });
    }

    private VehicleRequest request(VehicleRegistrationEntity.VehicleType type, BigDecimal fee) {
        return new VehicleRequest(1, type, " 29a-12345 ", "Honda", fee, null, null, null);
    }

    private VehicleEntity existing(int id, int householdId, String plate) {
        VehicleEntity v = new VehicleEntity();
        v.setId(id);
        v.setHouseholdId(householdId);
        v.setLicensePlate(plate);
        v.setVehicleType("MOTORBIKE");
        v.setMonthlyFee(new BigDecimal("70000"));
        v.setStatus("ACTIVE");
        when(vehicleRepository.findById(id)).thenReturn(Optional.of(v));
        return v;
    }

    @Test
    void create_motorbikeWithoutFee_usesDefaultFeeAndNormalizesPlate() {
        VehicleResponse created = service.create(request(VehicleRegistrationEntity.VehicleType.MOTORBIKE, null));

        assertEquals("29A-12345", created.licensePlate());
        assertEquals(new BigDecimal("70000"), created.monthlyFee());
        assertEquals("ACTIVE", created.status());
        assertEquals("BM-0601", created.householdCode());
    }

    @Test
    void create_carWithoutFee_uses1200000() {
        VehicleResponse created = service.create(request(VehicleRegistrationEntity.VehicleType.CAR, null));

        assertEquals(new BigDecimal("1200000"), created.monthlyFee());
    }

    @Test
    void create_duplicatePlate_throws409() {
        when(vehicleRepository.findByLicensePlate("29A-12345")).thenReturn(Optional.of(new VehicleEntity()));

        BusinessException ex = assertThrows(BusinessException.class,
                () -> service.create(request(VehicleRegistrationEntity.VehicleType.CAR, null)));
        assertEquals("DUPLICATE_CODE", ex.getCode());
        verify(vehicleRepository, never()).save(any(VehicleEntity.class));
    }

    @Test
    void update_plateOfAnotherVehicle_throws409() {
        existing(5, 1, "30B-00000");
        VehicleEntity other = existing(6, 1, "29A-12345");
        when(vehicleRepository.findByLicensePlate("29A-12345")).thenReturn(Optional.of(other));

        assertThrows(BusinessException.class,
                () -> service.update(5, request(VehicleRegistrationEntity.VehicleType.MOTORBIKE, null)));
    }

    @Test
    void update_samePlateOfSameVehicle_isAllowed() {
        VehicleEntity v = existing(5, 1, "29A-12345");
        when(vehicleRepository.findByLicensePlate("29A-12345")).thenReturn(Optional.of(v));

        VehicleResponse updated = service.update(5,
                request(VehicleRegistrationEntity.VehicleType.MOTORBIKE, new BigDecimal("80000")));

        assertEquals(new BigDecimal("80000"), updated.monthlyFee());
    }

    @Test
    void update_unknownVehicle_throws404() {
        when(vehicleRepository.findById(404)).thenReturn(Optional.empty());

        assertThrows(ResourceNotFoundException.class,
                () -> service.update(404, request(VehicleRegistrationEntity.VehicleType.CAR, null)));
    }

    @Test
    void delete_vehicleWithCards_throws409() {
        existing(5, 1, "29A-12345");
        when(parkingCardRepository.findByVehicleId(5)).thenReturn(List.of(new ParkingCardEntity()));

        BusinessException ex = assertThrows(BusinessException.class, () -> service.delete(5));
        assertEquals("VEHICLE_IN_USE", ex.getCode());
        verify(vehicleRepository, never()).delete(any(VehicleEntity.class));
    }

    @Test
    void delete_vehicleWithoutCards_deletesIt() {
        VehicleEntity v = existing(5, 1, "29A-12345");
        when(parkingCardRepository.findByVehicleId(5)).thenReturn(List.of());

        service.delete(5);

        verify(vehicleRepository).delete(v);
    }

    @Test
    void findAll_loadsHouseholdsInOneQueryAndReturnsOwnerName() {
        VehicleEntity v = existing(5, 1, "29A-12345");
        when(vehicleRepository.findAll()).thenReturn(List.of(v));
        HouseholdEntity owner = new HouseholdEntity();
        owner.setId(1);
        owner.setHouseholdCode("BM-0601");
        owner.setOwnerName("Phạm Văn Thái");
        owner.setStatus("ACTIVE");
        when(householdRepository.findAllById(any())).thenReturn(List.of(owner));

        List<VehicleResponse> rows = service.findAll();

        assertEquals(1, rows.size());
        assertEquals("BM-0601", rows.get(0).householdCode());
        assertEquals("Phạm Văn Thái", rows.get(0).ownerName());
        verify(householdRepository).findAllById(any());
    }

    @Test
    void updateStatus_inactive_setsStatus() {
        VehicleEntity v = existing(5, 1, "29A-12345");

        VehicleResponse updated = service.updateStatus(5, "inactive");

        assertEquals("INACTIVE", updated.status());
        assertEquals("INACTIVE", v.getStatus());
    }

    @Test
    void updateStatus_invalid_throws400() {
        existing(5, 1, "29A-12345");

        BusinessException ex = assertThrows(BusinessException.class, () -> service.updateStatus(5, "DELETED"));
        assertEquals("VALIDATION_ERROR", ex.getCode());
    }
}
