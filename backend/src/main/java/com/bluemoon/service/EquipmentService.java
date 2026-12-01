package com.bluemoon.service;

import com.bluemoon.dto.maintenance.EquipmentRequest;
import com.bluemoon.dto.maintenance.EquipmentResponse;
import com.bluemoon.entity.EquipmentEntity;
import com.bluemoon.exception.BusinessException;
import com.bluemoon.exception.ResourceNotFoundException;
import com.bluemoon.repository.EquipmentRepository;
import com.bluemoon.repository.MaintenanceScheduleRepository;
import com.bluemoon.repository.MaintenanceTaskRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class EquipmentService {

    private final EquipmentRepository equipmentRepository;
    private final MaintenanceScheduleRepository maintenanceScheduleRepository;
    private final MaintenanceTaskRepository maintenanceTaskRepository;

    /**
     * Lists equipment filtered by optional status and search query (name or location).
     */
    @Transactional(readOnly = true)
    public List<EquipmentResponse> findAll(String status, String q) {
        String normalizedStatus = normalize(status);
        String normalizedQuery = normalize(q);
        return equipmentRepository.search(normalizedStatus, normalizedQuery).stream()
                .map(this::toResponse)
                .toList();
    }

    /**
     * Creates a new equipment record.
     */
    @Transactional
    public EquipmentResponse create(EquipmentRequest request) {
        EquipmentEntity entity = new EquipmentEntity();
        applyRequest(entity, request);
        return toResponse(equipmentRepository.save(entity));
    }

    /**
     * Updates an existing equipment record.
     */
    @Transactional
    public EquipmentResponse update(Integer id, EquipmentRequest request) {
        EquipmentEntity entity = findEntity(id);
        applyRequest(entity, request);
        return toResponse(equipmentRepository.save(entity));
    }

    /**
     * Deletes an equipment record when it has no linked schedules or tasks.
     */
    @Transactional
    public void delete(Integer id) {
        EquipmentEntity entity = findEntity(id);
        if (maintenanceScheduleRepository.existsByEquipmentId(id)
                || maintenanceTaskRepository.existsByEquipmentId(id)) {
            throw new BusinessException(
                    "EQUIPMENT_IN_USE",
                    HttpStatus.CONFLICT,
                    "Thiết bị đang có lịch hoặc công việc bảo trì, không thể xóa"
            );
        }
        equipmentRepository.delete(entity);
    }

    private EquipmentEntity findEntity(Integer id) {
        return equipmentRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy thiết bị với id = " + id));
    }

    private void applyRequest(EquipmentEntity entity, EquipmentRequest request) {
        entity.setName(request.name().trim());
        entity.setLocation(normalize(request.location()));
        entity.setStatus(request.status().trim());
        entity.setInstalledAt(request.installedAt());
        entity.setNote(normalize(request.note()));
    }

    private String normalize(String value) {
        if (value == null) {
            return null;
        }
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }

    private EquipmentResponse toResponse(EquipmentEntity entity) {
        return new EquipmentResponse(
                entity.getId(),
                entity.getName(),
                entity.getLocation(),
                entity.getStatus(),
                entity.getInstalledAt(),
                entity.getNote(),
                entity.getCreatedAt(),
                entity.getUpdatedAt()
        );
    }
}
