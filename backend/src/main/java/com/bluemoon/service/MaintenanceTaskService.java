package com.bluemoon.service;

import com.bluemoon.dto.maintenance.MaintenanceTaskAssignRequest;
import com.bluemoon.dto.maintenance.MaintenanceTaskRequest;
import com.bluemoon.dto.maintenance.MaintenanceTaskResponse;
import com.bluemoon.dto.maintenance.MaintenanceTaskStatusRequest;
import com.bluemoon.entity.MaintenanceTaskEntity;
import com.bluemoon.entity.TechnicianEntity;
import com.bluemoon.entity.UserEntity;
import com.bluemoon.enums.Priority;
import com.bluemoon.enums.TechnicianStatus;
import com.bluemoon.exception.BusinessException;
import com.bluemoon.exception.ResourceNotFoundException;
import com.bluemoon.repository.EquipmentRepository;
import com.bluemoon.repository.MaintenanceScheduleRepository;
import com.bluemoon.repository.MaintenanceTaskRepository;
import com.bluemoon.repository.TechnicianRepository;
import com.bluemoon.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;

@Service
@RequiredArgsConstructor
public class MaintenanceTaskService {

    private final MaintenanceTaskRepository maintenanceTaskRepository;
    private final EquipmentRepository equipmentRepository;
    private final MaintenanceScheduleRepository maintenanceScheduleRepository;
    private final TechnicianRepository technicianRepository;
    private final UserRepository userRepository;

    /**
     * Lists maintenance tasks filtered by technician and status.
     * Technicians are restricted to tasks assigned to their own technician profile.
     */
    @Transactional(readOnly = true)
    public List<MaintenanceTaskResponse> findAll(Integer technicianId, String status, String username) {
        Integer effectiveTechnicianId = resolveTechnicianScope(technicianId, username);
        if (effectiveTechnicianId != null && effectiveTechnicianId < 0) {
            return List.of();
        }
        String normalizedStatus = normalize(status);
        return maintenanceTaskRepository.search(effectiveTechnicianId, normalizedStatus).stream()
                .map(this::toResponse)
                .toList();
    }

    /**
     * Creates a new maintenance task.
     */
    @Transactional
    public MaintenanceTaskResponse create(MaintenanceTaskRequest request) {
        validateReferences(request.equipmentId(), request.scheduleId(), request.technicianId());
        MaintenanceTaskEntity entity = new MaintenanceTaskEntity();
        applyRequest(entity, request, "PENDING");
        return toResponse(maintenanceTaskRepository.save(entity));
    }

    /**
     * Updates an existing maintenance task.
     */
    @Transactional
    public MaintenanceTaskResponse update(Integer id, MaintenanceTaskRequest request) {
        MaintenanceTaskEntity entity = findEntity(id);
        validateReferences(request.equipmentId(), request.scheduleId(), request.technicianId());
        applyRequest(entity, request, entity.getStatus());
        return toResponse(maintenanceTaskRepository.save(entity));
    }

    /**
     * Deletes a maintenance task by ID.
     */
    @Transactional
    public void delete(Integer id) {
        MaintenanceTaskEntity entity = findEntity(id);
        maintenanceTaskRepository.delete(entity);
    }

    /**
     * Assigns a maintenance task to an active technician.
     */
    @Transactional
    public MaintenanceTaskResponse assign(Integer id, MaintenanceTaskAssignRequest request) {
        MaintenanceTaskEntity entity = findEntity(id);
        ensureActiveTechnician(request.technicianId());
        entity.setTechnicianId(request.technicianId());
        return toResponse(maintenanceTaskRepository.save(entity));
    }

    /**
     * Updates the status (and optional result) of a maintenance task.
     * Technicians can only update tasks assigned to their own technician profile.
     */
    @Transactional
    public MaintenanceTaskResponse updateStatus(Integer id, MaintenanceTaskStatusRequest request, String username) {
        MaintenanceTaskEntity entity = findEntity(id);
        enforceTechnicianOwnership(entity, username);

        String nextStatus = request.status().trim();
        entity.setStatus(nextStatus);
        if ("IN_PROGRESS".equals(nextStatus) && entity.getStartDate() == null) {
            entity.setStartDate(LocalDate.now());
        }
        if ("DONE".equals(nextStatus) && entity.getEndDate() == null) {
            entity.setEndDate(LocalDate.now());
        }
        String result = normalize(request.result());
        if (result != null) {
            entity.setResult(result);
        }
        return toResponse(maintenanceTaskRepository.save(entity));
    }

    private MaintenanceTaskEntity findEntity(Integer id) {
        return maintenanceTaskRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy công việc bảo trì với id = " + id));
    }

    private void validateReferences(Integer equipmentId, Integer scheduleId, Integer technicianId) {
        if (!equipmentRepository.existsById(equipmentId)) {
            throw new ResourceNotFoundException("Không tìm thấy thiết bị với id = " + equipmentId);
        }
        if (scheduleId != null && !maintenanceScheduleRepository.existsById(scheduleId)) {
            throw new ResourceNotFoundException("Không tìm thấy lịch bảo trì với id = " + scheduleId);
        }
        if (technicianId != null) {
            ensureActiveTechnician(technicianId);
        }
    }

    private void ensureActiveTechnician(Integer technicianId) {
        TechnicianEntity technician = technicianRepository.findById(technicianId)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy kỹ thuật viên với id = " + technicianId));
        if (technician.getStatus() == TechnicianStatus.INACTIVE) {
            throw new BusinessException(
                    "TECHNICIAN_INACTIVE",
                    HttpStatus.CONFLICT,
                    "Kỹ thuật viên đã ngừng hoạt động, không thể giao việc"
            );
        }
    }

    private void enforceTechnicianOwnership(MaintenanceTaskEntity entity, String username) {
        if (username == null) {
            return;
        }
        UserEntity currentUser = userRepository.findByUsername(username).orElse(null);
        if (currentUser == null || !"TECHNICIAN".equals(currentUser.getRole())) {
            return;
        }
        TechnicianEntity ownProfile = technicianRepository.findByUserId(currentUser.getId()).orElse(null);
        if (ownProfile == null || !ownProfile.getId().equals(entity.getTechnicianId())) {
            throw new BusinessException(
                    "FORBIDDEN",
                    HttpStatus.FORBIDDEN,
                    "Bạn chỉ được cập nhật công việc được giao cho mình"
            );
        }
    }

    private void applyRequest(MaintenanceTaskEntity entity,
                              MaintenanceTaskRequest request,
                              String fallbackStatus) {
        entity.setEquipmentId(request.equipmentId());
        entity.setScheduleId(request.scheduleId());
        entity.setTechnicianId(request.technicianId());
        entity.setTitle(request.title().trim());
        entity.setDescription(normalize(request.description()));
        entity.setPriority(request.priority() != null ? request.priority() : Priority.MEDIUM);
        entity.setStartDate(request.startDate());
        entity.setEndDate(request.endDate());
        String status = normalize(request.status());
        entity.setStatus(status != null ? status : fallbackStatus);
        entity.setResult(normalize(request.result()));
    }

    private Integer resolveTechnicianScope(Integer requestedTechnicianId, String username) {
        if (username == null) {
            return requestedTechnicianId;
        }
        UserEntity currentUser = userRepository.findByUsername(username).orElse(null);
        if (currentUser == null || !"TECHNICIAN".equals(currentUser.getRole())) {
            return requestedTechnicianId;
        }
        TechnicianEntity ownProfile = technicianRepository.findByUserId(currentUser.getId()).orElse(null);
        if (ownProfile == null) {
            // Technician account has no linked profile yet, so no tasks should be exposed.
            return -1;
        }
        if (requestedTechnicianId != null && !requestedTechnicianId.equals(ownProfile.getId())) {
            throw new BusinessException("FORBIDDEN", HttpStatus.FORBIDDEN, "Bạn chỉ được xem công việc của mình");
        }
        return ownProfile.getId();
    }

    private String normalize(String value) {
        if (value == null) {
            return null;
        }
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }

    private MaintenanceTaskResponse toResponse(MaintenanceTaskEntity entity) {
        return new MaintenanceTaskResponse(
                entity.getId(),
                entity.getEquipmentId(),
                entity.getScheduleId(),
                entity.getTechnicianId(),
                entity.getTitle(),
                entity.getDescription(),
                entity.getPriority(),
                entity.getStartDate(),
                entity.getEndDate(),
                entity.getStatus(),
                entity.getResult(),
                entity.getAcceptedBy(),
                entity.getAcceptedAt(),
                entity.getCreatedAt(),
                entity.getUpdatedAt()
        );
    }
}
