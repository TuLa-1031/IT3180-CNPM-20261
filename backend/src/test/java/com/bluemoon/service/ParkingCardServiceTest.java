package com.bluemoon.service;

import com.bluemoon.dto.ParkingCardLockRequest;
import com.bluemoon.dto.ParkingCardRequest;
import com.bluemoon.dto.ParkingCardResponse;
import com.bluemoon.entity.ParkingCardEntity;
import com.bluemoon.entity.VehicleEntity;
import com.bluemoon.exception.BusinessException;
import com.bluemoon.exception.ResourceNotFoundException;
import com.bluemoon.repository.ParkingCardRepository;
import com.bluemoon.repository.VehicleRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

import java.util.Optional;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class ParkingCardServiceTest {

    @Mock private ParkingCardRepository cardRepository;
    @Mock private VehicleRepository vehicleRepository;

    private ParkingCardService service;
    private final AtomicInteger ids = new AtomicInteger(100);

    @BeforeEach
    void setUp() {
        service = new ParkingCardService(cardRepository, vehicleRepository);
        VehicleEntity vehicle = new VehicleEntity();
        vehicle.setId(20);
        vehicle.setHouseholdId(1);
        vehicle.setLicensePlate("29A-12345");
        when(vehicleRepository.findById(20)).thenReturn(Optional.of(vehicle));
        when(cardRepository.save(any(ParkingCardEntity.class))).thenAnswer(inv -> {
            ParkingCardEntity c = inv.getArgument(0);
            if (c.getId() == null) {
                c.setId(ids.incrementAndGet());
            }
            return c;
        });
    }

    private ParkingCardEntity card(int id, ParkingCardEntity.Status status) {
        ParkingCardEntity c = new ParkingCardEntity();
        c.setId(id);
        c.setVehicleId(20);
        c.setCardCode("PC-0000" + id);
        c.setStatus(status);
        when(cardRepository.findById(id)).thenReturn(Optional.of(c));
        return c;
    }

    @Test
    void issue_vehicleWithoutActiveCard_createsActiveCardWithGeneratedCode() {
        ParkingCardResponse issued = service.issue(new ParkingCardRequest(20, "Thẻ mới"));

        assertEquals("ACTIVE", issued.status());
        assertEquals("PC-00101", issued.cardCode());
        assertEquals("29A-12345", issued.licensePlate());
    }

    @Test
    void issue_vehicleAlreadyHasActiveCard_throws409() {
        when(cardRepository.findFirstByVehicleIdAndStatus(20, ParkingCardEntity.Status.ACTIVE))
                .thenReturn(Optional.of(new ParkingCardEntity()));

        BusinessException ex = assertThrows(BusinessException.class,
                () -> service.issue(new ParkingCardRequest(20, null)));
        assertEquals("DUPLICATE_CODE", ex.getCode());
    }

    @Test
    void issue_unknownVehicle_throws404() {
        when(vehicleRepository.findById(404)).thenReturn(Optional.empty());

        assertThrows(ResourceNotFoundException.class, () -> service.issue(new ParkingCardRequest(404, null)));
    }

    @Test
    void lock_activeCard_becomesLockedWithReason() {
        ParkingCardEntity c = card(1, ParkingCardEntity.Status.ACTIVE);

        ParkingCardResponse locked = service.lock(1, new ParkingCardLockRequest(" Mất thẻ "));

        assertEquals("LOCKED", locked.status());
        assertEquals("Mất thẻ", c.getLockedReason());
    }

    @Test
    void lock_alreadyLocked_throws409() {
        card(1, ParkingCardEntity.Status.LOCKED);

        BusinessException ex = assertThrows(BusinessException.class, () -> service.lock(1, null));
        assertEquals("CARD_ALREADY_LOCKED", ex.getCode());
    }

    @Test
    void lock_replacedCard_throws400() {
        card(1, ParkingCardEntity.Status.REPLACED);

        BusinessException ex = assertThrows(BusinessException.class, () -> service.lock(1, null));
        assertEquals("VALIDATION_ERROR", ex.getCode());
    }

    @Test
    void reissue_lockedCard_createsNewActiveAndMarksOldReplaced() {
        ParkingCardEntity old = card(1, ParkingCardEntity.Status.LOCKED);

        ParkingCardResponse fresh = service.reissue(1);

        assertEquals("ACTIVE", fresh.status());
        assertEquals(ParkingCardEntity.Status.REPLACED, old.getStatus());
        assertEquals(fresh.id(), old.getReplacedById());
    }

    @Test
    void reissue_replacedCard_throws400() {
        card(1, ParkingCardEntity.Status.REPLACED);

        assertThrows(BusinessException.class, () -> service.reissue(1));
    }

    @Test
    void listByHousehold_queriesOnlyThatHousehold() {
        when(cardRepository.searchByHousehold(eq(1), any(), any(org.springframework.data.domain.Pageable.class)))
                .thenReturn(org.springframework.data.domain.Page.empty());

        assertEquals(0, service.listByHousehold(1, null, 0, 20).getTotalElements());
        org.mockito.Mockito.verify(cardRepository).searchByHousehold(eq(1), any(), any(org.springframework.data.domain.Pageable.class));
    }
}
