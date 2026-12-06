package com.bluemoon.service;

import com.bluemoon.dto.maintenance.MaintenanceTaskAssignRequest;
import com.bluemoon.dto.maintenance.MaintenanceTaskRequest;
import com.bluemoon.dto.maintenance.MaintenanceTaskResponse;
import com.bluemoon.dto.maintenance.MaintenanceTaskStatusRequest;
import com.bluemoon.entity.MaintenanceScheduleEntity;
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
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.Set;

@Service
@RequiredArgsConstructor
public class MaintenanceTaskService {

    private static final Map<String, Set<String>> ALLOWED_STATUS_TRANSITIONS = Map.of(
            "PENDING", Set.of("PENDING", "IN_PROGRESS", "CANCELLED"),
            "IN_PROGRESS", Set.of("IN_PROGRESS", "DONE", "CANCELLED"),
            "DONE", Set.of("DONE"),
            "CANCELLED", Set.of("CANCELLED")
    );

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
        String requestedStatus = normalize(request.status());
        if (requestedStatus != null) {
            ensureTransitionAllowed(entity.getStatus(), requestedStatus);
        }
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
        ensureTaskIsAssignable(entity);
        ensureActiveTechnician(request.technicianId());
        entity.setTechnicianId(request.technicianId());
        return toResponse(maintenanceTaskRepository.save(entity));
    }

    /**
     * Updates the status (and optional result) of a maintenance task.
     * Technicians can only update tasks assigned to their own technician profile.
     * Only the transitions defined in ALLOWED_STATUS_TRANSITIONS are accepted.
     */
    @Transactional
    public MaintenanceTaskResponse updateStatus(Integer id, MaintenanceTaskStatusRequest request, String username) {
        MaintenanceTaskEntity entity = findEntity(id);
        boolean technician = enforceTechnicianOwnership(entity, username);

        String nextStatus = request.status().trim();
        ensureTransitionAllowed(entity.getStatus(), nextStatus);
        if (technician && "CANCELLED".equals(nextStatus)) {
            throw new BusinessException(
                    "FORBIDDEN",
                    HttpStatus.FORBIDDEN,
                    "Chỉ quản lý mới được hủy công việc bảo trì"
            );
        }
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

    /**
     * Marks a completed maintenance task as accepted by the current manager/admin.
     */
    @Transactional
    public MaintenanceTaskResponse accept(Integer id, String username) {
        MaintenanceTaskEntity entity = findEntity(id);
        if (!"DONE".equals(entity.getStatus())) {
            throw new BusinessException(
                    "TASK_INVALID_STATE",
                    HttpStatus.CONFLICT,
                    "Chỉ nghiệm thu được công việc đã hoàn thành"
            );
        }
        if (entity.getAcceptedAt() != null) {
            throw new BusinessException(
                    "TASK_ALREADY_ACCEPTED",
                    HttpStatus.CONFLICT,
                    "Công việc này đã được nghiệm thu"
            );
        }
        UserEntity acceptor = username == null ? null : userRepository.findByUsername(username).orElse(null);
        entity.setAcceptedBy(acceptor != null ? acceptor.getId() : null);
        entity.setAcceptedAt(LocalDateTime.now());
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
        if (scheduleId != null) {
            MaintenanceScheduleEntity schedule = maintenanceScheduleRepository.findById(scheduleId)
                    .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy lịch bảo trì với id = " + scheduleId));
            if (!schedule.getEquipmentId().equals(equipmentId)) {
                throw new BusinessException(
                        "VALIDATION_ERROR",
                        HttpStatus.BAD_REQUEST,
                        "Lịch bảo trì không thuộc thiết bị đã chọn"
                );
            }
        }
        if (technicianId != null) {
            ensureActiveTechnician(technicianId);
        }
    }

    private void ensureTaskIsAssignable(MaintenanceTaskEntity entity) {
        if ("DONE".equals(entity.getStatus()) || "CANCELLED".equals(entity.getStatus())) {
            throw new BusinessException(
                    "TASK_INVALID_STATE",
                    HttpStatus.CONFLICT,
                    "Không thể giao việc đã hoàn thành hoặc đã hủy"
            );
        }
    }

    private void ensureTransitionAllowed(String currentStatus, String nextStatus) {
        Set<String> allowed = ALLOWED_STATUS_TRANSITIONS.getOrDefault(currentStatus, Set.of(nextStatus));
        if (!allowed.contains(nextStatus)) {
            throw new BusinessException(
                    "TASK_INVALID_STATE",
                    HttpStatus.CONFLICT,
                    "Không thể chuyển trạng thái công việc từ " + currentStatus + " sang " + nextStatus
            );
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

    private boolean enforceTechnicianOwnership(MaintenanceTaskEntity entity, String username) {
        if (username == null) {
            return false;
        }
        UserEntity currentUser = userRepository.findByUsername(username).orElse(null);
        if (currentUser == null || !"TECHNICIAN".equals(currentUser.getRole())) {
            return false;
        }
        TechnicianEntity ownProfile = technicianRepository.findByUserId(currentUser.getId()).orElse(null);
        if (ownProfile == null || !ownProfile.getId().equals(entity.getTechnicianId())) {
            throw new BusinessException(
                    "FORBIDDEN",
                    HttpStatus.FORBIDDEN,
                    "Bạn chỉ được cập nhật công việc được giao cho mình"
            );
        }
        return true;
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
