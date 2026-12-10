package com.bluemoon.service;

import com.bluemoon.dto.PageResponse;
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
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;

@Service
@RequiredArgsConstructor
public class VehicleRegistrationService {

    static final int DEFAULT_SIZE = 20;
    static final int MAX_SIZE = 100;

    private final VehicleRegistrationRepository registrationRepository;
    private final VehicleRepository vehicleRepository;
    private final ParkingCardRepository cardRepository;
    private final ParkingCardService cardService;
    private final HouseholdRepository householdRepository;
    private final UserRepository userRepository;

    @Transactional
    public VehicleRegistrationResponse create(VehicleRegistrationRequest request, String username) {
        if (request.householdId() == null) {
            throw new BusinessException("VALIDATION_ERROR", HttpStatus.BAD_REQUEST, "Chọn hộ gia đình");
        }
        HouseholdEntity household = householdRepository.findById(request.householdId())
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy hộ gia đình"));
        if (!"ACTIVE".equals(household.getStatus())) {
            throw new BusinessException("HOUSEHOLD_INACTIVE", HttpStatus.CONFLICT,
                    "Hộ gia đình đã chuyển đi");
        }
        String plate = VehicleService.normalizePlate(request.licensePlate());
        if (registrationRepository.existsByLicensePlateAndStatus(plate, VehicleRegistrationEntity.Status.PENDING)) {
            throw new BusinessException("DUPLICATE_CODE", HttpStatus.CONFLICT,
                    "Biển số đang có yêu cầu chờ duyệt");
        }
        vehicleRepository.findByLicensePlate(plate)
                .filter(v -> !v.getHouseholdId().equals(household.getId()))
                .ifPresent(v -> { throw new BusinessException("DUPLICATE_CODE", HttpStatus.CONFLICT,
                        "Biển số đã đăng ký cho hộ khác"); });

        VehicleRegistrationEntity entity = new VehicleRegistrationEntity();
        entity.setHouseholdId(household.getId());
        entity.setLicensePlate(plate);
        entity.setVehicleType(request.vehicleType());
        entity.setBrand(blankToNull(request.brand()));
        entity.setOwnerName(request.ownerName().trim());
        entity.setStatus(VehicleRegistrationEntity.Status.PENDING);
        entity.setRequestedBy(findUser(username).getId());
        return toResponse(registrationRepository.save(entity), household);
    }

    @Transactional(readOnly = true)
    public PageResponse<VehicleRegistrationResponse> list(VehicleRegistrationEntity.Status status,
                                                          Integer householdId, int page, int size) {
        int safeSize = size <= 0 ? DEFAULT_SIZE : Math.min(size, MAX_SIZE);
        Page<VehicleRegistrationEntity> result = registrationRepository.search(
                status, householdId, PageRequest.of(Math.max(page, 0), safeSize));
        return new PageResponse<>(result.getContent().stream().map(this::toResponse).toList(),
                result.getNumber(), result.getSize(), result.getTotalElements(), result.getTotalPages());
    }

    @Transactional(readOnly = true)
    public VehicleRegistrationResponse get(Integer id) {
        return toResponse(findOrThrow(id));
    }

    /**
     * Duyệt trong một giao dịch: tạo xe nếu chưa có, cấp thẻ ACTIVE, đánh dấu APPROVED.
     * Duyệt lại yêu cầu đã xử lý trả 409 REGISTRATION_NOT_PENDING.
     */
    @Transactional
    public VehicleRegistrationResponse approve(Integer id, String username) {
        VehicleRegistrationEntity entity = findOrThrow(id);
        ensurePending(entity);
        UserEntity user = findUser(username);

        VehicleEntity vehicle = vehicleRepository.findByLicensePlate(entity.getLicensePlate()).orElse(null);
        if (vehicle != null && !vehicle.getHouseholdId().equals(entity.getHouseholdId())) {
            throw new BusinessException("DUPLICATE_CODE", HttpStatus.CONFLICT,
                    "Biển số đã đăng ký cho hộ khác");
        }
        if (vehicle == null) {
            vehicle = new VehicleEntity();
            vehicle.setHouseholdId(entity.getHouseholdId());
            vehicle.setVehicleType(entity.getVehicleType().name());
            vehicle.setLicensePlate(entity.getLicensePlate());
            vehicle.setBrand(entity.getBrand());
            vehicle.setMonthlyFee(VehicleService.defaultFee(entity.getVehicleType()));
            vehicle.setRegisteredDate(LocalDate.now());
            vehicle.setStatus("ACTIVE");
            vehicle = vehicleRepository.save(vehicle);
        }
        if (cardRepository.findFirstByVehicleIdAndStatus(vehicle.getId(), ParkingCardEntity.Status.ACTIVE).isEmpty()) {
            cardService.issueFor(vehicle.getId(), null);
        }

        entity.setVehicleId(vehicle.getId());
        entity.setStatus(VehicleRegistrationEntity.Status.APPROVED);
        entity.setProcessedBy(user.getId());
        entity.setProcessedAt(LocalDateTime.now());
        return toResponse(registrationRepository.save(entity));
    }

    @Transactional
    public VehicleRegistrationResponse reject(Integer id, VehicleRegistrationRejectRequest request, String username) {
        VehicleRegistrationEntity entity = findOrThrow(id);
        ensurePending(entity);
        UserEntity user = findUser(username);

        entity.setStatus(VehicleRegistrationEntity.Status.REJECTED);
        entity.setRejectReason(request.reason().trim());
        entity.setProcessedBy(user.getId());
        entity.setProcessedAt(LocalDateTime.now());
        return toResponse(registrationRepository.save(entity));
    }

    private void ensurePending(VehicleRegistrationEntity entity) {
        if (entity.getStatus() != VehicleRegistrationEntity.Status.PENDING) {
            throw new BusinessException("REGISTRATION_NOT_PENDING", HttpStatus.CONFLICT,
                    "Yêu cầu không ở trạng thái chờ duyệt");
        }
    }

    private VehicleRegistrationEntity findOrThrow(Integer id) {
        return registrationRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy yêu cầu đăng ký"));
    }

    private UserEntity findUser(String username) {
        return userRepository.findByUsername(username)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy tài khoản " + username));
    }

    private VehicleRegistrationResponse toResponse(VehicleRegistrationEntity e) {
        return toResponse(e, householdRepository.findById(e.getHouseholdId()).orElse(null));
    }

    private VehicleRegistrationResponse toResponse(VehicleRegistrationEntity e, HouseholdEntity household) {
        return new VehicleRegistrationResponse(e.getId(), e.getHouseholdId(),
                household != null ? household.getHouseholdCode() : null,
                household != null ? household.getApartmentNumber() : null,
                e.getVehicleId(), e.getLicensePlate(), e.getVehicleType().name(), e.getBrand(),
                e.getOwnerName(), e.getStatus().name(), e.getRejectReason(),
                e.getRequestedBy(), e.getProcessedBy(), e.getProcessedAt(), e.getCreatedAt());
    }

    private static String blankToNull(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }
}
