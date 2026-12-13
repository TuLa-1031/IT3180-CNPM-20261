package com.bluemoon.service;

import com.bluemoon.dto.VehicleRequest;
import com.bluemoon.dto.VehicleResponse;
import com.bluemoon.entity.HouseholdEntity;
import com.bluemoon.entity.VehicleEntity;
import com.bluemoon.entity.VehicleRegistrationEntity;
import com.bluemoon.exception.BusinessException;
import com.bluemoon.exception.ResourceNotFoundException;
import com.bluemoon.repository.HouseholdRepository;
import com.bluemoon.repository.ParkingCardRepository;
import com.bluemoon.repository.VehicleRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class VehicleService {

    /** Phí tháng mặc định theo loại xe (dữ liệu mẫu và spec UC05). */
    public static final BigDecimal MOTORBIKE_FEE = new BigDecimal("70000");
    public static final BigDecimal CAR_FEE = new BigDecimal("1200000");

    private final VehicleRepository vehicleRepository;
    private final HouseholdRepository householdRepository;
    private final ParkingCardRepository parkingCardRepository;

    /** Một query hộ cho cả danh sách (tránh N+1), trả kèm mã hộ và tên chủ hộ. */
    @Transactional(readOnly = true)
    public List<VehicleResponse> findAll() {
        List<VehicleEntity> vehicles = vehicleRepository.findAll();
        Set<Integer> householdIds = vehicles.stream()
                .map(VehicleEntity::getHouseholdId)
                .filter(Objects::nonNull)
                .collect(Collectors.toSet());
        Map<Integer, HouseholdEntity> households = householdIds.isEmpty() ? Map.of()
                : householdRepository.findAllById(householdIds).stream()
                        .collect(Collectors.toMap(HouseholdEntity::getId, Function.identity()));
        return vehicles.stream().map(v -> toResponse(v, households.get(v.getHouseholdId()))).toList();
    }

    @Transactional(readOnly = true)
    public VehicleResponse get(Integer id) {
        return toResponse(findOrThrow(id));
    }

    @Transactional
    public VehicleResponse create(VehicleRequest request) {
        HouseholdEntity household = activeHousehold(request.householdId());
        String plate = normalizePlate(request.licensePlate());
        if (vehicleRepository.findByLicensePlate(plate).isPresent()) {
            throw duplicatePlate();
        }

        VehicleEntity entity = new VehicleEntity();
        entity.setHouseholdId(household.getId());
        apply(entity, request, plate);
        entity.setRegisteredDate(request.registeredDate() != null ? request.registeredDate() : LocalDate.now());
        return toResponse(vehicleRepository.save(entity), household);
    }

    @Transactional
    public VehicleResponse update(Integer id, VehicleRequest request) {
        VehicleEntity entity = findOrThrow(id);
        HouseholdEntity household = activeHousehold(request.householdId());
        String plate = normalizePlate(request.licensePlate());
        vehicleRepository.findByLicensePlate(plate)
                .filter(other -> !other.getId().equals(id))
                .ifPresent(other -> { throw duplicatePlate(); });

        entity.setHouseholdId(household.getId());
        apply(entity, request, plate);
        if (request.registeredDate() != null) {
            entity.setRegisteredDate(request.registeredDate());
        }
        return toResponse(vehicleRepository.save(entity), household);
    }

    /** Không xóa xe còn thẻ gửi xe: phải khóa/thay thẻ và gỡ thẻ trước. */
    @Transactional
    public void delete(Integer id) {
        VehicleEntity entity = findOrThrow(id);
        if (!parkingCardRepository.findByVehicleId(id).isEmpty()) {
            throw new BusinessException("VEHICLE_IN_USE", HttpStatus.CONFLICT,
                    "Xe còn thẻ gửi xe, không thể xóa");
        }
        vehicleRepository.delete(entity);
    }

    public static BigDecimal defaultFee(VehicleRegistrationEntity.VehicleType type) {
        return type == VehicleRegistrationEntity.VehicleType.CAR ? CAR_FEE : MOTORBIKE_FEE;
    }

    public static String normalizePlate(String plate) {
        return plate.trim().toUpperCase(Locale.ROOT);
    }

    private void apply(VehicleEntity entity, VehicleRequest request, String plate) {
        entity.setVehicleType(request.vehicleType().name());
        entity.setLicensePlate(plate);
        entity.setBrand(blankToNull(request.brand()));
        entity.setMonthlyFee(request.monthlyFee() != null ? request.monthlyFee() : defaultFee(request.vehicleType()));
        entity.setStatus(request.status() != null ? request.status() : "ACTIVE");
        entity.setNote(blankToNull(request.note()));
    }

    private HouseholdEntity activeHousehold(Integer householdId) {
        HouseholdEntity household = householdRepository.findById(householdId)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy hộ gia đình"));
        if (!"ACTIVE".equals(household.getStatus())) {
            throw new BusinessException("HOUSEHOLD_INACTIVE", HttpStatus.CONFLICT,
                    "Hộ gia đình đã chuyển đi");
        }
        return household;
    }

    private VehicleEntity findOrThrow(Integer id) {
        return vehicleRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy phương tiện"));
    }

    private BusinessException duplicatePlate() {
        return new BusinessException("DUPLICATE_CODE", HttpStatus.CONFLICT, "Biển số đã tồn tại");
    }

    private VehicleResponse toResponse(VehicleEntity entity) {
        return toResponse(entity, householdRepository.findById(entity.getHouseholdId()).orElse(null));
    }

    private VehicleResponse toResponse(VehicleEntity e, HouseholdEntity household) {
        return new VehicleResponse(e.getId(), e.getHouseholdId(),
                household != null ? household.getHouseholdCode() : null,
                household != null ? household.getOwnerName() : null,
                e.getVehicleType(), e.getLicensePlate(), e.getBrand(), e.getMonthlyFee(),
                e.getRegisteredDate(), e.getStatus(), e.getNote());
    }

    /** Đổi nhanh trạng thái phương tiện ACTIVE/INACTIVE (PATCH /api/vehicles/{id}/status). */
    @Transactional
    public VehicleResponse updateStatus(Integer id, String status) {
        VehicleEntity entity = findOrThrow(id);
        String normalized = status == null ? null : status.trim().toUpperCase(Locale.ROOT);
        if (!"ACTIVE".equals(normalized) && !"INACTIVE".equals(normalized)) {
            throw new BusinessException("VALIDATION_ERROR", HttpStatus.BAD_REQUEST,
                    "Trạng thái phải là ACTIVE hoặc INACTIVE");
        }
        entity.setStatus(normalized);
        return toResponse(vehicleRepository.save(entity));
    }

    private static String blankToNull(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }
}
