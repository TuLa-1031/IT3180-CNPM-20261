package com.bluemoon.service;

import com.bluemoon.dto.household.HouseholdResponse;
import com.bluemoon.dto.household.HouseholdRequest;
import com.bluemoon.dto.ErrorResponse;
import com.bluemoon.entity.HouseholdEntity;
import com.bluemoon.exception.BusinessException;
import com.bluemoon.exception.ResourceNotFoundException;
import com.bluemoon.repository.HouseholdRepository;
import com.bluemoon.repository.PaymentRepository;
import com.bluemoon.repository.ResidentRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class HouseholdService {

    private final HouseholdRepository householdRepository;
    private final ResidentRepository residentRepository;
    private final PaymentRepository paymentRepository;

    @Transactional(readOnly = true)
    public List<HouseholdResponse> findAll(String query, String status) {
        return householdRepository.search(normalize(query), normalize(status)).stream()
                .map(this::toResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public HouseholdResponse findById(Integer id) {
        return toResponse(findEntity(id));
    }

    @Transactional
    public HouseholdResponse create(HouseholdRequest request) {
        String householdCode = request.householdCode().trim();
        if (householdRepository.existsByHouseholdCode(householdCode)) {
            throw duplicateCode();
        }
        HouseholdEntity entity = new HouseholdEntity();
        applyRequest(entity, request);
        return toResponse(householdRepository.save(entity));
    }

    @Transactional
    public HouseholdResponse update(Integer id, HouseholdRequest request) {
        HouseholdEntity entity = findEntity(id);
        String householdCode = request.householdCode().trim();
        if (householdRepository.existsByHouseholdCode(householdCode)
                && !householdCode.equals(entity.getHouseholdCode())) {
            throw duplicateCode();
        }
        applyRequest(entity, request);
        return toResponse(householdRepository.save(entity));
    }

    @Transactional
    public void delete(Integer id) {
        HouseholdEntity entity = findEntity(id);
        if (residentRepository.existsByHouseholdId(id) || paymentRepository.existsByHouseholdId(id)) {
            throw new BusinessException("HOUSEHOLD_IN_USE", HttpStatus.CONFLICT,
                    "Hộ gia đình đã có nhân khẩu hoặc thanh toán, không thể xóa");
        }
        householdRepository.delete(entity);
    }

    private void applyRequest(HouseholdEntity entity, HouseholdRequest request) {
        if (!"ACTIVE".equals(request.status()) && !"MOVED_OUT".equals(request.status())) {
            throw new BusinessException("VALIDATION_ERROR", HttpStatus.BAD_REQUEST,
                    "Trạng thái hộ không hợp lệ");
        }
        entity.setHouseholdCode(request.householdCode().trim());
        entity.setApartmentNumber(request.apartmentNumber().trim());
        entity.setFloor(request.floor());
        entity.setArea(request.area());
        entity.setOwnerName(request.ownerName().trim());
        entity.setPhone(normalize(request.phone()));
        entity.setMoveInDate(request.moveInDate());
        entity.setStatus(request.status());
    }

    private BusinessException duplicateCode() {
        return new BusinessException("DUPLICATE_CODE", HttpStatus.CONFLICT,
                "Mã hộ đã tồn tại",
                List.of(new ErrorResponse.FieldError("householdCode", "đã tồn tại")));
    }

    private HouseholdEntity findEntity(Integer id) {
        return householdRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy hộ gia đình"));
    }

    private HouseholdResponse toResponse(HouseholdEntity household) {
        return new HouseholdResponse(
                household.getId(),
                household.getHouseholdCode(),
                household.getApartmentNumber(),
                household.getFloor(),
                household.getArea(),
                household.getOwnerName(),
                household.getPhone(),
                household.getMoveInDate(),
                household.getStatus(),
                household.getCreatedAt(),
                household.getUpdatedAt()
        );
    }

    private String normalize(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }
}

