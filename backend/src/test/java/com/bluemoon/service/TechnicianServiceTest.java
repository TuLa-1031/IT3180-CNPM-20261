package com.bluemoon.service;

import com.bluemoon.dto.maintenance.TechnicianRequest;
import com.bluemoon.dto.maintenance.TechnicianResponse;
import com.bluemoon.entity.TechnicianEntity;
import com.bluemoon.entity.UserEntity;
import com.bluemoon.enums.TechnicianStatus;
import com.bluemoon.exception.BusinessException;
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
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class TechnicianServiceTest {

    @Mock private TechnicianRepository technicianRepository;
    @Mock private UserRepository userRepository;

    private TechnicianService service;

    @BeforeEach
    void setUp() {
        service = new TechnicianService(technicianRepository, userRepository);
    }

    private UserEntity user(Integer id, String role) {
        UserEntity entity = new UserEntity();
        entity.setId(id);
        entity.setUsername("user" + id);
        entity.setRole(role);
        return entity;
    }

    private TechnicianEntity technician(Integer id, Integer userId) {
        TechnicianEntity entity = new TechnicianEntity();
        entity.setId(id);
        entity.setUserId(userId);
        entity.setFullName("Kỹ thuật viên " + id);
        entity.setStatus(TechnicianStatus.ACTIVE);
        return entity;
    }

    @Test
    void create_linkingNonTechnicianUser_throwsValidationError() {
        when(userRepository.findById(7)).thenReturn(Optional.of(user(7, "RESIDENT")));

        TechnicianRequest request = new TechnicianRequest("Nguyễn Văn A", "Điện", "0909000000", null, 7);

        BusinessException error = assertThrows(BusinessException.class, () -> service.create(request));

        assertEquals("VALIDATION_ERROR", error.getCode());
        assertEquals(HttpStatus.BAD_REQUEST, error.getStatus());
        verify(technicianRepository, never()).save(any());
    }

    @Test
    void create_userAlreadyLinked_throwsDuplicateTechnicianUser() {
        when(userRepository.findById(7)).thenReturn(Optional.of(user(7, "TECHNICIAN")));
        when(technicianRepository.findByUserId(7)).thenReturn(Optional.of(technician(4, 7)));

        TechnicianRequest request = new TechnicianRequest("Nguyễn Văn A", "Điện", "0909000000", null, 7);

        BusinessException error = assertThrows(BusinessException.class, () -> service.create(request));

        assertEquals("DUPLICATE_TECHNICIAN_USER", error.getCode());
        assertEquals(HttpStatus.CONFLICT, error.getStatus());
        verify(technicianRepository, never()).save(any());
    }

    @Test
    void create_withoutUserLink_defaultsActive() {
        when(technicianRepository.save(any(TechnicianEntity.class))).thenAnswer(inv -> {
            TechnicianEntity entity = inv.getArgument(0);
            entity.setId(9);
            return entity;
        });

        TechnicianResponse created = service.create(
                new TechnicianRequest("  Trần Văn B  ", "  HVAC  ", " 0909111222 ", null, null));

        assertEquals("Trần Văn B", created.getFullName());
        assertEquals("HVAC", created.getSpecialty());
        assertEquals("0909111222", created.getPhone());
        assertEquals(TechnicianStatus.ACTIVE, created.getStatus());
    }
}
