package com.bluemoon.service;

import com.bluemoon.dto.maintenance.TechnicianRequest;
import com.bluemoon.dto.maintenance.TechnicianResponse;
import com.bluemoon.entity.TechnicianEntity;
import com.bluemoon.entity.UserEntity;
import com.bluemoon.enums.TechnicianStatus;
import com.bluemoon.exception.BusinessException;
import com.bluemoon.exception.ResourceNotFoundException;
import com.bluemoon.repository.TechnicianRepository;
import com.bluemoon.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class TechnicianService {

    private final TechnicianRepository technicianRepository;
    private final UserRepository userRepository;

    /**
     * Lists all technician profiles ordered by ID ascending.
     */
    @Transactional(readOnly = true)
    public List<TechnicianResponse> findAll() {
        return technicianRepository.findAll(Sort.by("id").ascending()).stream()
                .map(this::toResponse)
                .toList();
    }

    /**
     * Creates a new technician profile.
     */
    @Transactional
    public TechnicianResponse create(TechnicianRequest request) {
        validateUserLink(request.userId(), null);
        TechnicianEntity entity = new TechnicianEntity();
        applyRequest(entity, request, TechnicianStatus.ACTIVE);
        return toResponse(technicianRepository.save(entity));
    }

    /**
     * Updates an existing technician profile.
     */
    @Transactional
    public TechnicianResponse update(Integer id, TechnicianRequest request) {
        TechnicianEntity entity = technicianRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy kỹ thuật viên với id = " + id));
        validateUserLink(request.userId(), id);
        applyRequest(entity, request, entity.getStatus());
        return toResponse(technicianRepository.save(entity));
    }

    private void validateUserLink(Integer userId, Integer currentTechnicianId) {
        if (userId == null) {
            return;
        }
        UserEntity user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy tài khoản người dùng với id = " + userId));
        if (!"TECHNICIAN".equals(user.getRole())) {
            throw new BusinessException(
                    "VALIDATION_ERROR",
                    HttpStatus.BAD_REQUEST,
                    "Tài khoản được liên kết phải có vai trò TECHNICIAN"
            );
        }
        technicianRepository.findByUserId(userId).ifPresent(existing -> {
            if (!existing.getId().equals(currentTechnicianId)) {
                throw new BusinessException(
                        "DUPLICATE_TECHNICIAN_USER",
                        HttpStatus.CONFLICT,
                        "Tài khoản này đã được liên kết với kỹ thuật viên khác"
                );
            }
        });
    }

    private void applyRequest(TechnicianEntity entity,
                              TechnicianRequest request,
                              TechnicianStatus fallbackStatus) {
        entity.setFullName(request.fullName().trim());
        entity.setSpecialty(normalize(request.specialty()));
        entity.setPhone(normalize(request.phone()));
        entity.setStatus(request.status() != null ? request.status() : fallbackStatus);
        entity.setUserId(request.userId());
    }

    private String normalize(String value) {
        if (value == null) {
            return null;
        }
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }

    private TechnicianResponse toResponse(TechnicianEntity entity) {
        return new TechnicianResponse(
                entity.getId(),
                entity.getFullName(),
                entity.getSpecialty(),
                entity.getPhone(),
                entity.getStatus(),
                entity.getUserId(),
                entity.getCreatedAt(),
                entity.getUpdatedAt()
        );
    }
}
