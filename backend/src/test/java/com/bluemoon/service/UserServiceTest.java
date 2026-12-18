package com.bluemoon.service;

import com.bluemoon.dto.UserDTO;
import com.bluemoon.dto.user.UserCreateRequest;
import com.bluemoon.dto.user.UserStatusRequest;
import com.bluemoon.entity.UserEntity;
import com.bluemoon.exception.BusinessException;
import com.bluemoon.repository.ResidentRepository;
import com.bluemoon.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class UserServiceTest {

    @Mock private UserRepository userRepository;
    @Mock private ResidentRepository residentRepository;
    @Mock private PasswordEncoder passwordEncoder;

    private UserService service;

    @BeforeEach
    void setUp() {
        service = new UserService(userRepository, residentRepository, passwordEncoder);
    }

    private UserEntity user(Integer id) {
        UserEntity entity = new UserEntity();
        entity.setId(id);
        entity.setUsername("user" + id);
        entity.setFullName("Tài khoản " + id);
        entity.setRole("RESIDENT");
        entity.setStatus("ACTIVE");
        return entity;
    }

    @Test
    void create_residentWithResidentLink_hashesPasswordAndKeeepsLink() {
        when(userRepository.existsByUsername("newresident")).thenReturn(false);
        when(userRepository.findByEmail("newresident@example.com")).thenReturn(Optional.empty());
        when(residentRepository.existsById(2)).thenReturn(true);
        when(userRepository.findByResidentId(2)).thenReturn(Optional.empty());
        when(passwordEncoder.encode("123456")).thenReturn("hashed");
        when(userRepository.save(any(UserEntity.class))).thenAnswer(invocation -> {
            UserEntity entity = invocation.getArgument(0);
            entity.setId(20);
            return entity;
        });

        UserDTO result = service.create(new UserCreateRequest(
                "newresident", "123456", "Nguyễn Văn Test", "newresident@example.com",
                "0900000000", "RESIDENT", null, 2));

        assertEquals(20, result.getId());
        assertEquals("RESIDENT", result.getRole());
        assertEquals(2, result.getResidentId());
        verify(passwordEncoder).encode("123456");
        verify(userRepository).save(any(UserEntity.class));
    }

    @Test
    void create_duplicateUsername_throwsDuplicateCode() {
        when(userRepository.existsByUsername("admin")).thenReturn(true);

        BusinessException error = assertThrows(BusinessException.class, () -> service.create(
                new UserCreateRequest("admin", "123456", "Trùng tên", null, null, "MANAGER", null, null)));

        assertEquals("DUPLICATE_CODE", error.getCode());
        assertEquals(HttpStatus.CONFLICT, error.getStatus());
        verify(userRepository, never()).save(any());
    }

    @Test
    void create_invalidRole_throwsValidationError() {
        when(userRepository.existsByUsername("newuser")).thenReturn(false);

        BusinessException error = assertThrows(BusinessException.class, () -> service.create(
                new UserCreateRequest("newuser", "123456", "Vai trò sai", null, null, "SUPERUSER", null, null)));

        assertEquals("VALIDATION_ERROR", error.getCode());
        assertEquals(HttpStatus.BAD_REQUEST, error.getStatus());
        verify(userRepository, never()).save(any());
    }

    @Test
    void create_nonResidentWithResidentLink_throwsValidationError() {
        when(userRepository.existsByUsername("stafflink")).thenReturn(false);

        BusinessException error = assertThrows(BusinessException.class, () -> service.create(
                new UserCreateRequest("stafflink", "123456", "Nhân viên", null, null, "MANAGER", null, 2)));

        assertEquals("VALIDATION_ERROR", error.getCode());
        verify(userRepository, never()).save(any());
    }

    @Test
    void create_residentAlreadyLinked_throwsDuplicateCode() {
        when(userRepository.existsByUsername("otherresident")).thenReturn(false);
        when(residentRepository.existsById(2)).thenReturn(true);
        when(userRepository.findByResidentId(2)).thenReturn(Optional.of(user(1)));

        BusinessException error = assertThrows(BusinessException.class, () -> service.create(
                new UserCreateRequest("otherresident", "123456", "Cư dân khác", null, null, "RESIDENT", null, 2)));

        assertEquals("DUPLICATE_CODE", error.getCode());
        verify(userRepository, never()).save(any());
    }

    @Test
    void updateStatus_locksActiveAccount() {
        UserEntity entity = user(5);
        when(userRepository.findById(5)).thenReturn(Optional.of(entity));
        when(userRepository.save(any(UserEntity.class))).thenAnswer(invocation -> invocation.getArgument(0));

        UserDTO result = service.updateStatus(5, new UserStatusRequest("LOCKED"));

        assertEquals("LOCKED", result.getStatus());
        assertEquals("LOCKED", entity.getStatus());
    }

    @Test
    void updateStatus_invalidStatus_throwsValidationError() {
        when(userRepository.findById(5)).thenReturn(Optional.of(user(5)));

        BusinessException error = assertThrows(BusinessException.class,
                () -> service.updateStatus(5, new UserStatusRequest("DISABLED")));

        assertEquals("VALIDATION_ERROR", error.getCode());
        verify(userRepository, never()).save(any());
    }
}
