package com.bluemoon.service;

import com.bluemoon.dto.maintenance.MaintenanceScheduleRequest;
import com.bluemoon.dto.maintenance.MaintenanceScheduleResponse;
import com.bluemoon.entity.MaintenanceScheduleEntity;
import com.bluemoon.enums.MaintenanceFrequency;
import com.bluemoon.exception.ResourceNotFoundException;
import com.bluemoon.repository.EquipmentRepository;
import com.bluemoon.repository.MaintenanceScheduleRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;

@Service
@RequiredArgsConstructor
public class MaintenanceScheduleService {

    private final MaintenanceScheduleRepository maintenanceScheduleRepository;
    private final EquipmentRepository equipmentRepository;

    /**
     * Lists maintenance schedules filtered by optional equipment ID and planned date range.
     */
    @Transactional(readOnly = true)
    public List<MaintenanceScheduleResponse> findAll(Integer equipmentId, LocalDate from, LocalDate to) {
        return maintenanceScheduleRepository.search(equipmentId, from, to).stream()
                .map(this::toResponse)
                .toList();
    }

    /**
     * Creates a maintenance schedule for an existing equipment item.
     */
    @Transactional
    public MaintenanceScheduleResponse create(MaintenanceScheduleRequest request) {
        ensureEquipmentExists(request.equipmentId());
        MaintenanceScheduleEntity entity = new MaintenanceScheduleEntity();
        applyRequest(entity, request, "PLANNED");
        return toResponse(maintenanceScheduleRepository.save(entity));
    }

    /**
     * Updates an existing maintenance schedule.
     */
    @Transactional
    public MaintenanceScheduleResponse update(Integer id, MaintenanceScheduleRequest request) {
        MaintenanceScheduleEntity entity = findEntity(id);
        ensureEquipmentExists(request.equipmentId());
        applyRequest(entity, request, entity.getStatus());
        return toResponse(maintenanceScheduleRepository.save(entity));
    }

    /**
     * Deletes a maintenance schedule by ID.
     */
    @Transactional
    public void delete(Integer id) {
        MaintenanceScheduleEntity entity = findEntity(id);
        maintenanceScheduleRepository.delete(entity);
    }

    private MaintenanceScheduleEntity findEntity(Integer id) {
        return maintenanceScheduleRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy lịch bảo trì với id = " + id));
    }

    private void ensureEquipmentExists(Integer equipmentId) {
        if (!equipmentRepository.existsById(equipmentId)) {
            throw new ResourceNotFoundException("Không tìm thấy thiết bị với id = " + equipmentId);
        }
    }

    private void applyRequest(MaintenanceScheduleEntity entity,
                              MaintenanceScheduleRequest request,
                              String fallbackStatus) {
        entity.setEquipmentId(request.equipmentId());
        entity.setPlannedDate(request.plannedDate());
        entity.setFrequency(request.frequency() != null ? request.frequency() : MaintenanceFrequency.MONTHLY);
        entity.setNote(normalize(request.note()));
        String status = normalize(request.status());
        entity.setStatus(status != null ? status : fallbackStatus);
    }

    private String normalize(String value) {
        if (value == null) {
            return null;
        }
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }

    private MaintenanceScheduleResponse toResponse(MaintenanceScheduleEntity entity) {
        return new MaintenanceScheduleResponse(
                entity.getId(),
                entity.getEquipmentId(),
                entity.getPlannedDate(),
                entity.getFrequency(),
                entity.getNote(),
                entity.getStatus(),
                entity.getCreatedAt(),
                entity.getUpdatedAt()
        );
    }
}
