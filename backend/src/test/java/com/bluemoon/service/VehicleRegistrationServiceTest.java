package com.bluemoon.service;

import com.bluemoon.dto.VehicleRegistrationRejectRequest;
import com.bluemoon.dto.VehicleRegistrationRequest;
import com.bluemoon.dto.VehicleRegistrationResponse;
import com.bluemoon.entity.HouseholdEntity;
import com.bluemoon.entity.ParkingCardEntity;
import com.bluemoon.entity.UserEntity;
import com.bluemoon.entity.VehicleEntity;
import com.bluemoon.entity.VehicleRegistrationEntity;
import com.bluemoon.exception.BusinessException;
import com.bluemoon.exception.ResourceNotFoundException;
import com.bluemoon.repository.HouseholdRepository;
import com.bluemoon.repository.ParkingCardRepository;
import com.bluemoon.repository.UserRepository;
import com.bluemoon.repository.VehicleRegistrationRepository;
import com.bluemoon.repository.VehicleRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

import java.math.BigDecimal;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class VehicleRegistrationServiceTest {

    @Mock private VehicleRegistrationRepository registrationRepository;
    @Mock private VehicleRepository vehicleRepository;
    @Mock private ParkingCardRepository cardRepository;
    @Mock private ParkingCardService cardService;
    @Mock private HouseholdRepository householdRepository;
    @Mock private UserRepository userRepository;

    private VehicleRegistrationService service;
    private HouseholdEntity household;

    @BeforeEach
    void setUp() {
        service = new VehicleRegistrationService(registrationRepository, vehicleRepository, cardRepository,
                cardService, householdRepository, userRepository);
        household = new HouseholdEntity();
        household.setId(1);
        household.setHouseholdCode("BM-0601");
        household.setStatus("ACTIVE");
        when(householdRepository.findById(1)).thenReturn(Optional.of(household));
        UserEntity manager = new UserEntity();
        manager.setId(2);
        when(userRepository.findByUsername("manager")).thenReturn(Optional.of(manager));
        when(registrationRepository.save(any(VehicleRegistrationEntity.class))).thenAnswer(inv -> {
            VehicleRegistrationEntity r = inv.getArgument(0);
            if (r.getId() == null) {
                r.setId(10);
            }
            return r;
        });
        when(vehicleRepository.save(any(VehicleEntity.class))).thenAnswer(inv -> {
            VehicleEntity v = inv.getArgument(0);
            v.setId(20);
            return v;
        });
        when(vehicleRepository.findByLicensePlate(anyString())).thenReturn(Optional.empty());
        when(cardRepository.findFirstByVehicleIdAndStatus(anyInt(), any())).thenReturn(Optional.empty());
    }

    private VehicleRegistrationEntity pending() {
        VehicleRegistrationEntity r = new VehicleRegistrationEntity();
        r.setId(10);
        r.setHouseholdId(1);
        r.setLicensePlate("29A-12345");
        r.setVehicleType(VehicleRegistrationEntity.VehicleType.MOTORBIKE);
        r.setOwnerName("Phạm Văn Thái");
        r.setStatus(VehicleRegistrationEntity.Status.PENDING);
        when(registrationRepository.findById(10)).thenReturn(Optional.of(r));
        return r;
    }

    @Test
    void create_validRequest_startsPendingWithNormalizedPlate() {
        VehicleRegistrationResponse created = service.create(new VehicleRegistrationRequest(
                1, " 29a-12345 ", VehicleRegistrationEntity.VehicleType.MOTORBIKE, "Honda", "Phạm Văn Thái"), "manager");

        assertEquals("PENDING", created.status());
        assertEquals("29A-12345", created.licensePlate());
        assertEquals(2, created.requestedBy());
    }

    @Test
    void create_inactiveHousehold_throws409() {
        household.setStatus("MOVED_OUT");

        BusinessException ex = assertThrows(BusinessException.class, () -> service.create(new VehicleRegistrationRequest(
                1, "29A-12345", VehicleRegistrationEntity.VehicleType.CAR, null, "A"), "manager"));
        assertEquals("HOUSEHOLD_INACTIVE", ex.getCode());
    }

    @Test
    void create_plateAlreadyPending_throws409() {
        when(registrationRepository.existsByLicensePlateAndStatus("29A-12345", VehicleRegistrationEntity.Status.PENDING))
                .thenReturn(true);

        BusinessException ex = assertThrows(BusinessException.class, () -> service.create(new VehicleRegistrationRequest(
                1, "29A-12345", VehicleRegistrationEntity.VehicleType.CAR, null, "A"), "manager"));
        assertEquals("DUPLICATE_CODE", ex.getCode());
    }

    @Test
    void approve_newVehicle_createsVehicleAndCard() {
        VehicleRegistrationEntity r = pending();

        VehicleRegistrationResponse approved = service.approve(10, "manager");

        assertEquals("APPROVED", approved.status());
        assertEquals(20, approved.vehicleId());
        assertEquals(2, r.getProcessedBy());
        assertNotNull(r.getProcessedAt());
        verify(vehicleRepository).save(any(VehicleEntity.class));
        verify(cardService).issueFor(20, null);
    }

    @Test
    void approve_newMotorbike_usesDefaultMonthlyFee() {
        pending();
        service.approve(10, "manager");

        org.mockito.ArgumentCaptor<VehicleEntity> captor = org.mockito.ArgumentCaptor.forClass(VehicleEntity.class);
        verify(vehicleRepository).save(captor.capture());
        assertEquals(new BigDecimal("70000"), captor.getValue().getMonthlyFee());
        assertEquals("MOTORBIKE", captor.getValue().getVehicleType());
    }

    @Test
    void approve_existingVehicleOfSameHousehold_reusesItWithoutDuplicate() {
        pending();
        VehicleEntity existing = new VehicleEntity();
        existing.setId(5);
        existing.setHouseholdId(1);
        when(vehicleRepository.findByLicensePlate("29A-12345")).thenReturn(Optional.of(existing));

        VehicleRegistrationResponse approved = service.approve(10, "manager");

        assertEquals(5, approved.vehicleId());
        verify(vehicleRepository, never()).save(any(VehicleEntity.class));
    }

    @Test
    void approve_existingActiveCard_doesNotIssueSecondCard() {
        pending();
        VehicleEntity existing = new VehicleEntity();
        existing.setId(5);
        existing.setHouseholdId(1);
        when(vehicleRepository.findByLicensePlate("29A-12345")).thenReturn(Optional.of(existing));
        when(cardRepository.findFirstByVehicleIdAndStatus(5, ParkingCardEntity.Status.ACTIVE))
                .thenReturn(Optional.of(new ParkingCardEntity()));

        service.approve(10, "manager");

        verify(cardService, never()).issueFor(anyInt(), any());
    }

    @Test
    void approve_plateBelongsToAnotherHousehold_throws409() {
        pending();
        VehicleEntity other = new VehicleEntity();
        other.setId(5);
        other.setHouseholdId(2);
        when(vehicleRepository.findByLicensePlate("29A-12345")).thenReturn(Optional.of(other));

        BusinessException ex = assertThrows(BusinessException.class, () -> service.approve(10, "manager"));
        assertEquals("DUPLICATE_CODE", ex.getCode());
    }

    @Test
    void approve_twice_throws409NotPending() {
        VehicleRegistrationEntity r = pending();
        r.setStatus(VehicleRegistrationEntity.Status.APPROVED);

        BusinessException ex = assertThrows(BusinessException.class, () -> service.approve(10, "manager"));
        assertEquals("REGISTRATION_NOT_PENDING", ex.getCode());
        verify(vehicleRepository, never()).save(any(VehicleEntity.class));
    }

    @Test
    void approve_unknownRegistration_throws404() {
        when(registrationRepository.findById(404)).thenReturn(Optional.empty());

        assertThrows(ResourceNotFoundException.class, () -> service.approve(404, "manager"));
    }

    @Test
    void reject_withReason_marksRejected() {
        VehicleRegistrationEntity r = pending();

        VehicleRegistrationResponse rejected = service.reject(10,
                new VehicleRegistrationRejectRequest("  Hết chỗ gửi xe  "), "manager");

        assertEquals("REJECTED", rejected.status());
        assertEquals("Hết chỗ gửi xe", r.getRejectReason());
        verify(cardService, never()).issueFor(anyInt(), any());
    }

    @Test
    void reject_alreadyApproved_throws409NotPending() {
        VehicleRegistrationEntity r = pending();
        r.setStatus(VehicleRegistrationEntity.Status.APPROVED);

        BusinessException ex = assertThrows(BusinessException.class,
                () -> service.reject(10, new VehicleRegistrationRejectRequest("x"), "manager"));
        assertEquals("REGISTRATION_NOT_PENDING", ex.getCode());
    }

    @Test
    void create_withoutHouseholdId_throws400() {
        BusinessException ex = assertThrows(BusinessException.class, () -> service.create(
                new VehicleRegistrationRequest(null, "29A-12345", VehicleRegistrationEntity.VehicleType.MOTORBIKE,
                        null, "Phạm Văn Thái"), "manager"));
        assertEquals("VALIDATION_ERROR", ex.getCode());
    }
}
