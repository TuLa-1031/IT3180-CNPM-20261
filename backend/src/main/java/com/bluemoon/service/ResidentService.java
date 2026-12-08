package com.bluemoon.service;

import com.bluemoon.dto.resident.ResidentResponse;
import com.bluemoon.dto.resident.ResidentRequest;
import com.bluemoon.dto.ErrorResponse;
import com.bluemoon.entity.ResidentEntity;
import com.bluemoon.exception.BusinessException;
import com.bluemoon.exception.ResourceNotFoundException;
import com.bluemoon.repository.HouseholdRepository;
import com.bluemoon.repository.ResidentRepository;
import com.bluemoon.repository.ResidenceChangeRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class ResidentService {

    private final ResidentRepository residentRepository;
    private final HouseholdRepository householdRepository;
    private final ResidenceChangeRepository residenceChangeRepository;

    @Transactional(readOnly = true)
    public List<ResidentResponse> findAll(Integer householdId, String query, String status) {
        return residentRepository.search(householdId, normalize(query), normalize(status)).stream()
                .map(this::toResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public ResidentResponse findById(Integer id) {
        return toResponse(findEntity(id));
    }

    @Transactional
    public ResidentResponse create(ResidentRequest request) {
        validateHousehold(request.householdId());
        validateIdentityCard(request.identityCard());
        if (request.identityCard() != null && !request.identityCard().trim().isEmpty()
                && residentRepository.existsByIdentityCard(request.identityCard().trim())) {
            throw duplicateIdentityCard();
        }
        ResidentEntity entity = new ResidentEntity();
        applyRequest(entity, request);
        return toResponse(residentRepository.save(entity));
    }

    @Transactional
    public ResidentResponse update(Integer id, ResidentRequest request) {
        ResidentEntity entity = findEntity(id);
        validateHousehold(request.householdId());
        validateIdentityCard(request.identityCard());
        String identityCard = normalize(request.identityCard());
        if (identityCard != null
                && residentRepository.existsByIdentityCard(identityCard)
                && !identityCard.equals(entity.getIdentityCard())) {
            throw duplicateIdentityCard();
        }
        applyRequest(entity, request);
        return toResponse(residentRepository.save(entity));
    }

    @Transactional
    public void delete(Integer id) {
        ResidentEntity entity = findEntity(id);
        if (residenceChangeRepository.existsByResidentId(id)) {
            throw new BusinessException("RESIDENT_IN_USE", HttpStatus.CONFLICT,
                    "Nhân khẩu đã có biến động, không thể xóa");
        }
        residentRepository.delete(entity);
    }

    private void applyRequest(ResidentEntity entity, ResidentRequest request) {
        if (!List.of("PERMANENT", "TEMPORARY_RESIDENCE", "TEMPORARY_ABSENCE", "MOVED_OUT")
                .contains(request.residenceStatus())) {
            throw new BusinessException("VALIDATION_ERROR", HttpStatus.BAD_REQUEST,
                    "Trạng thái cư trú không hợp lệ");
        }
        if (request.gender() != null
                && !List.of("MALE", "FEMALE", "OTHER").contains(request.gender())) {
            throw new BusinessException("VALIDATION_ERROR", HttpStatus.BAD_REQUEST,
                    "Giới tính không hợp lệ");
        }
        entity.setHouseholdId(request.householdId());
        entity.setFullName(request.fullName().trim());
        entity.setDateOfBirth(request.dateOfBirth());
        entity.setGender(normalize(request.gender()));
        entity.setIdentityCard(normalize(request.identityCard()));
        entity.setRelationshipToOwner(request.relationshipToOwner().trim());
        entity.setOccupation(normalize(request.occupation()));
        entity.setHometown(normalize(request.hometown()));
        entity.setResidenceStatus(request.residenceStatus());
        entity.setNote(normalize(request.note()));
    }

    private void validateHousehold(Integer householdId) {
        if (!householdRepository.existsById(householdId)) {
            throw new ResourceNotFoundException("Không tìm thấy hộ gia đình");
        }
    }

    private void validateIdentityCard(String identityCard) {
        String value = normalize(identityCard);
        if (value != null && (value.length() < 9 || value.length() > 12 || !value.matches("\\d+"))) {
            throw new BusinessException("VALIDATION_ERROR", HttpStatus.BAD_REQUEST,
                    "CCCD/CMND phải gồm 9-12 chữ số");
        }
    }

    private BusinessException duplicateIdentityCard() {
        return new BusinessException("DUPLICATE_CODE", HttpStatus.CONFLICT,
                "CCCD/CMND đã tồn tại",
                List.of(new ErrorResponse.FieldError("identityCard", "đã tồn tại")));
    }

    private ResidentEntity findEntity(Integer id) {
        return residentRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy nhân khẩu"));
    }

    private ResidentResponse toResponse(ResidentEntity resident) {
        return new ResidentResponse(
                resident.getId(),
                resident.getHouseholdId(),
                resident.getFullName(),
                resident.getDateOfBirth(),
                resident.getGender(),
                resident.getIdentityCard(),
                resident.getRelationshipToOwner(),
                resident.getOccupation(),
                resident.getHometown(),
                resident.getResidenceStatus(),
                resident.getNote(),
                resident.getCreatedAt(),
                resident.getUpdatedAt()
        );
    }

    private String normalize(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }
}

