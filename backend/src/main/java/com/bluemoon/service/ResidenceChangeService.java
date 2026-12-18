package com.bluemoon.service;

import com.bluemoon.dto.change.ResidenceChangeResponse;
import com.bluemoon.dto.change.ResidenceChangeRequest;
import com.bluemoon.entity.ResidenceChangeEntity;
import com.bluemoon.entity.HouseholdEntity;
import com.bluemoon.entity.ResidentEntity;
import com.bluemoon.exception.BusinessException;
import com.bluemoon.exception.ResourceNotFoundException;
import com.bluemoon.repository.HouseholdRepository;
import com.bluemoon.repository.ResidenceChangeRepository;
import com.bluemoon.repository.ResidentRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class ResidenceChangeService {

    private final ResidenceChangeRepository residenceChangeRepository;
    private final ResidentRepository residentRepository;
    private final HouseholdRepository householdRepository;

    @Transactional(readOnly = true)
    public List<ResidenceChangeResponse> findAll(Integer householdId, String changeType, String query) {
        return residenceChangeRepository.search(householdId, normalize(changeType), normalize(query)).stream()
                .map(this::toResponse)
                .toList();
    }

    /** Toàn bộ biến động của một nhân khẩu, dùng cho GET /api/residents/{id}/changes. */
    @Transactional(readOnly = true)
    public List<ResidenceChangeResponse> findByResidentId(Integer residentId) {
        if (!residentRepository.existsById(residentId)) {
            throw new ResourceNotFoundException("Không tìm thấy nhân khẩu với id = " + residentId);
        }
        return residenceChangeRepository.findByResidentId(residentId).stream()
                .map(this::toResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public ResidenceChangeResponse findById(Integer id) {
        return toResponse(findEntity(id));
    }

    @Transactional
    public ResidenceChangeResponse create(ResidenceChangeRequest request) {
        validateRequest(request);
        ResidenceChangeEntity entity = new ResidenceChangeEntity();
        applyRequest(entity, request);
        ResidenceChangeEntity saved = residenceChangeRepository.save(entity);
        applyResidenceStatus(request);
        return toResponse(saved);
    }

    @Transactional
    public ResidenceChangeResponse update(Integer id, ResidenceChangeRequest request) {
        ResidenceChangeEntity entity = findEntity(id);
        validateRequest(request);
        applyRequest(entity, request);
        ResidenceChangeEntity saved = residenceChangeRepository.save(entity);
        applyResidenceStatus(request);
        return toResponse(saved);
    }

    @Transactional
    public void delete(Integer id) {
        residenceChangeRepository.delete(findEntity(id));
    }

    private void validateRequest(ResidenceChangeRequest request) {
        if (!residentRepository.existsById(request.residentId())
                || !householdRepository.existsById(request.householdId())) {
            throw new ResourceNotFoundException("Không tìm thấy nhân khẩu hoặc hộ gia đình");
        }
        var resident = residentRepository.findById(request.residentId()).orElseThrow();
        if (!resident.getHouseholdId().equals(request.householdId())) {
            throw new BusinessException("VALIDATION_ERROR", HttpStatus.BAD_REQUEST,
                    "Nhân khẩu không thuộc hộ gia đình đã chọn");
        }
        if (!List.of("TEMPORARY_RESIDENCE", "TEMPORARY_ABSENCE", "MOVE_IN", "MOVE_OUT")
                .contains(request.changeType())) {
            throw new BusinessException("VALIDATION_ERROR", HttpStatus.BAD_REQUEST,
                    "Loại biến động không hợp lệ");
        }
        if (request.endDate() != null && request.endDate().isBefore(request.startDate())) {
            throw new BusinessException("VALIDATION_ERROR", HttpStatus.BAD_REQUEST,
                    "Ngày kết thúc phải sau hoặc bằng ngày bắt đầu");
        }
    }

    private void applyRequest(ResidenceChangeEntity entity, ResidenceChangeRequest request) {
        entity.setResidentId(request.residentId());
        entity.setHouseholdId(request.householdId());
        entity.setChangeType(request.changeType());
        entity.setStartDate(request.startDate());
        entity.setEndDate(request.endDate());
        entity.setDestinationOrOrigin(normalize(request.destinationOrOrigin()));
        entity.setReason(normalize(request.reason()));
    }

    private void applyResidenceStatus(ResidenceChangeRequest request) {
        ResidentEntity resident = residentRepository.findById(request.residentId()).orElseThrow();
        HouseholdEntity household = householdRepository.findById(request.householdId()).orElseThrow();

        switch (request.changeType()) {
            case "MOVE_OUT" -> {
                resident.setResidenceStatus("MOVED_OUT");
                boolean hasCurrentResidents = residentRepository.findByHouseholdId(household.getId()).stream()
                        .anyMatch(currentResident -> "PERMANENT".equals(currentResident.getResidenceStatus())
                                || "TEMPORARY_RESIDENCE".equals(currentResident.getResidenceStatus()));
                if (!hasCurrentResidents) {
                    household.setStatus("MOVED_OUT");
                }
            }
            case "MOVE_IN" -> {
                resident.setResidenceStatus("PERMANENT");
                if ("MOVED_OUT".equals(household.getStatus())) {
                    household.setStatus("ACTIVE");
                }
            }
            case "TEMPORARY_RESIDENCE" -> resident.setResidenceStatus("TEMPORARY_RESIDENCE");
            case "TEMPORARY_ABSENCE" -> resident.setResidenceStatus("TEMPORARY_ABSENCE");
            default -> { }
        }

        residentRepository.save(resident);
        householdRepository.save(household);
    }

    private ResidenceChangeEntity findEntity(Integer id) {
        return residenceChangeRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy biến động"));
    }

    private ResidenceChangeResponse toResponse(ResidenceChangeEntity change) {
        return new ResidenceChangeResponse(
                change.getId(),
                change.getResidentId(),
                change.getHouseholdId(),
                change.getChangeType(),
                change.getStartDate(),
                change.getEndDate(),
                change.getDestinationOrOrigin(),
                change.getReason(),
                change.getCreatedBy(),
                change.getCreatedAt(),
                change.getUpdatedAt()
        );
    }

    private String normalize(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }
}
