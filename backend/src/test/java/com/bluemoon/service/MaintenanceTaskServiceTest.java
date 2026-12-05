package com.bluemoon.service;

import com.bluemoon.dto.maintenance.MaintenanceTaskAssignRequest;
import com.bluemoon.dto.maintenance.MaintenanceTaskRequest;
import com.bluemoon.dto.maintenance.MaintenanceTaskResponse;
import com.bluemoon.dto.maintenance.MaintenanceTaskStatusRequest;
import com.bluemoon.entity.MaintenanceScheduleEntity;
import com.bluemoon.entity.MaintenanceTaskEntity;
import com.bluemoon.entity.TechnicianEntity;
import com.bluemoon.entity.UserEntity;
import com.bluemoon.enums.TechnicianStatus;
import com.bluemoon.exception.BusinessException;
import com.bluemoon.repository.EquipmentRepository;
import com.bluemoon.repository.MaintenanceScheduleRepository;
import com.bluemoon.repository.MaintenanceTaskRepository;
import com.bluemoon.repository.TechnicianRepository;
import com.bluemoon.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class MaintenanceTaskServiceTest {

    @Mock private MaintenanceTaskRepository maintenanceTaskRepository;
    @Mock private EquipmentRepository equipmentRepository;
    @Mock private MaintenanceScheduleRepository maintenanceScheduleRepository;
    @Mock private TechnicianRepository technicianRepository;
    @Mock private UserRepository userRepository;

    private MaintenanceTaskService service;

    @BeforeEach
    void setUp() {
        service = new MaintenanceTaskService(
                maintenanceTaskRepository,
                equipmentRepository,
                maintenanceScheduleRepository,
                technicianRepository,
                userRepository
        );
    }

    private MaintenanceTaskEntity task(Integer id, String status, Integer technicianId) {
        MaintenanceTaskEntity entity = new MaintenanceTaskEntity();
        entity.setId(id);
        entity.setEquipmentId(1);
        entity.setTechnicianId(technicianId);
        entity.setTitle("Bảo trì thang máy");
        entity.setStatus(status);
        return entity;
    }

    private TechnicianEntity technician(Integer id, Integer userId, TechnicianStatus status) {
        TechnicianEntity entity = new TechnicianEntity();
        entity.setId(id);
        entity.setUserId(userId);
        entity.setFullName("Kỹ thuật viên " + id);
        entity.setStatus(status);
        return entity;
    }

    private UserEntity user(Integer id, String username, String role) {
        UserEntity entity = new UserEntity();
        entity.setId(id);
        entity.setUsername(username);
        entity.setRole(role);
        return entity;
    }

    @Test
    void assign_inactiveTechnician_throwsTechnicianInactive() {
        when(maintenanceTaskRepository.findById(10)).thenReturn(Optional.of(task(10, "PENDING", null)));
        when(technicianRepository.findById(5))
                .thenReturn(Optional.of(technician(5, null, TechnicianStatus.INACTIVE)));

        BusinessException error = assertThrows(BusinessException.class,
                () -> service.assign(10, new MaintenanceTaskAssignRequest(5)));

        assertEquals("TECHNICIAN_INACTIVE", error.getCode());
        assertEquals(HttpStatus.CONFLICT, error.getStatus());
        verify(maintenanceTaskRepository, never()).save(any());
    }

    @Test
    void assign_doneTask_throwsTaskInvalidState() {
        when(maintenanceTaskRepository.findById(10)).thenReturn(Optional.of(task(10, "DONE", 1)));

        BusinessException error = assertThrows(BusinessException.class,
                () -> service.assign(10, new MaintenanceTaskAssignRequest(2)));

        assertEquals("TASK_INVALID_STATE", error.getCode());
        assertEquals(HttpStatus.CONFLICT, error.getStatus());
        verify(technicianRepository, never()).findById(any());
    }

    @Test
    void updateStatus_otherTechnicianTask_throwsForbidden() {
        when(maintenanceTaskRepository.findById(10)).thenReturn(Optional.of(task(10, "PENDING", 2)));
        when(userRepository.findByUsername("kythuat")).thenReturn(Optional.of(user(7, "kythuat", "TECHNICIAN")));
        when(technicianRepository.findByUserId(7))
                .thenReturn(Optional.of(technician(1, 7, TechnicianStatus.ACTIVE)));

        BusinessException error = assertThrows(BusinessException.class,
                () -> service.updateStatus(10, new MaintenanceTaskStatusRequest("IN_PROGRESS", null), "kythuat"));

        assertEquals("FORBIDDEN", error.getCode());
        assertEquals(HttpStatus.FORBIDDEN, error.getStatus());
        verify(maintenanceTaskRepository, never()).save(any());
    }

    @Test
    void updateStatus_doneToPending_throwsTaskInvalidState() {
        when(maintenanceTaskRepository.findById(10)).thenReturn(Optional.of(task(10, "DONE", 1)));

        BusinessException error = assertThrows(BusinessException.class,
                () -> service.updateStatus(10, new MaintenanceTaskStatusRequest("PENDING", null), null));

        assertEquals("TASK_INVALID_STATE", error.getCode());
        assertEquals(HttpStatus.CONFLICT, error.getStatus());
        verify(maintenanceTaskRepository, never()).save(any());
    }

    @Test
    void updateStatus_inProgressToDone_setsEndDate() {
        MaintenanceTaskEntity entity = task(10, "IN_PROGRESS", 1);
        when(maintenanceTaskRepository.findById(10)).thenReturn(Optional.of(entity));
        when(maintenanceTaskRepository.save(any(MaintenanceTaskEntity.class)))
                .thenAnswer(inv -> inv.getArgument(0));

        MaintenanceTaskResponse updated = service.updateStatus(
                10, new MaintenanceTaskStatusRequest("DONE", "Đã thay vòng bi"), null);

        assertEquals("DONE", updated.getStatus());
        assertNotNull(updated.getEndDate());
        assertEquals("Đã thay vòng bi", updated.getResult());
    }

    @Test
    void updateStatus_technicianCancelsTask_throwsForbidden() {
        when(userRepository.findByUsername("kythuat")).thenReturn(Optional.of(user(7, "kythuat", "TECHNICIAN")));
        when(technicianRepository.findByUserId(7))
                .thenReturn(Optional.of(technician(1, 7, TechnicianStatus.ACTIVE)));
        when(maintenanceTaskRepository.findById(10)).thenReturn(Optional.of(task(10, "PENDING", 1)));

        BusinessException error = assertThrows(BusinessException.class,
                () -> service.updateStatus(10, new MaintenanceTaskStatusRequest("CANCELLED", null), "kythuat"));

        assertEquals("FORBIDDEN", error.getCode());
        assertEquals(HttpStatus.FORBIDDEN, error.getStatus());
        verify(maintenanceTaskRepository, never()).save(any());
    }

    @Test
    void create_scheduleOfAnotherEquipment_throwsValidationError() {
        MaintenanceScheduleEntity schedule = new MaintenanceScheduleEntity();
        schedule.setId(3);
        schedule.setEquipmentId(2);

        when(equipmentRepository.existsById(1)).thenReturn(true);
        when(maintenanceScheduleRepository.findById(3)).thenReturn(Optional.of(schedule));

        MaintenanceTaskRequest request = new MaintenanceTaskRequest(
                1, 3, null, "Bảo trì sai thiết bị", null, null, null, null, null, null);

        BusinessException error = assertThrows(BusinessException.class, () -> service.create(request));

        assertEquals("VALIDATION_ERROR", error.getCode());
        assertEquals(HttpStatus.BAD_REQUEST, error.getStatus());
        verify(maintenanceTaskRepository, never()).save(any());
    }
}
