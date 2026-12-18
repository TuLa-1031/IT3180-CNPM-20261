package com.bluemoon.service;

import com.bluemoon.dto.ErrorResponse;
import com.bluemoon.dto.UserDTO;
import com.bluemoon.dto.user.UserCreateRequest;
import com.bluemoon.dto.user.UserStatusRequest;
import com.bluemoon.dto.user.UserUpdateRequest;
import com.bluemoon.entity.UserEntity;
import com.bluemoon.exception.BusinessException;
import com.bluemoon.exception.ResourceNotFoundException;
import com.bluemoon.repository.ResidentRepository;
import com.bluemoon.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Set;

@Service
@RequiredArgsConstructor
public class UserService {

    private static final Set<String> ROLES = Set.of("ADMIN", "MANAGER", "ACCOUNTANT", "TECHNICIAN", "RESIDENT");
    private static final Set<String> ACCOUNT_STATUSES = Set.of("ACTIVE", "LOCKED");

    private final UserRepository userRepository;
    private final ResidentRepository residentRepository;
    private final PasswordEncoder passwordEncoder;

    @Transactional(readOnly = true)
    public List<UserDTO> findAll() {
        return userRepository.findAll().stream()
                .map(this::toDTO)
                .toList();
    }

    @Transactional
    public UserDTO create(UserCreateRequest request) {
        String username = request.username().trim();
        if (userRepository.existsByUsername(username)) {
            throw duplicate("username", "Tên đăng nhập đã tồn tại");
        }
        String email = normalize(request.email());
        if (email != null && userRepository.findByEmail(email).isPresent()) {
            throw duplicate("email", "Email đã được sử dụng");
        }
        String role = validateRole(request.role());
        String status = request.status() == null || request.status().isBlank()
                ? "ACTIVE" : validateStatus(request.status());
        Integer residentId = validateResidentLink(request.residentId(), role, null);

        UserEntity user = new UserEntity();
        user.setUsername(username);
        user.setPassword(passwordEncoder.encode(request.password()));
        user.setFullName(request.fullName().trim());
        user.setEmail(email);
        user.setPhone(normalize(request.phone()));
        user.setRole(role);
        user.setStatus(status);
        user.setResidentId(residentId);
        return toDTO(userRepository.save(user));
    }

    @Transactional
    public UserDTO update(Integer id, UserUpdateRequest request) {
        UserEntity user = findEntity(id);
        String email = normalize(request.email());
        if (email != null) {
            userRepository.findByEmail(email).ifPresent(other -> {
                if (!other.getId().equals(id)) {
                    throw duplicate("email", "Email đã được sử dụng");
                }
            });
        }
        String role = validateRole(request.role());
        String status = request.status() == null || request.status().isBlank()
                ? user.getStatus() : validateStatus(request.status());
        Integer residentId = validateResidentLink(request.residentId(), role, id);

        user.setFullName(request.fullName().trim());
        user.setEmail(email);
        user.setPhone(normalize(request.phone()));
        user.setRole(role);
        user.setStatus(status);
        user.setResidentId(residentId);
        if (request.password() != null && !request.password().isBlank()) {
            user.setPassword(passwordEncoder.encode(request.password()));
        }
        return toDTO(userRepository.save(user));
    }

    @Transactional
    public UserDTO updateStatus(Integer id, UserStatusRequest request) {
        UserEntity user = findEntity(id);
        user.setStatus(validateStatus(request.status()));
        return toDTO(userRepository.save(user));
    }

    private UserEntity findEntity(Integer id) {
        return userRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy tài khoản với id = " + id));
    }

    private String validateRole(String value) {
        String role = value == null ? null : value.trim().toUpperCase();
        if (role == null || !ROLES.contains(role)) {
            throw new BusinessException("VALIDATION_ERROR", HttpStatus.BAD_REQUEST,
                    "Vai trò không hợp lệ",
                    List.of(new ErrorResponse.FieldError("role", "Vai trò không hợp lệ")));
        }
        return role;
    }

    private String validateStatus(String value) {
        String status = value == null ? null : value.trim().toUpperCase();
        if (status == null || !ACCOUNT_STATUSES.contains(status)) {
            throw new BusinessException("VALIDATION_ERROR", HttpStatus.BAD_REQUEST,
                    "Trạng thái tài khoản không hợp lệ",
                    List.of(new ErrorResponse.FieldError("status", "Trạng thái tài khoản không hợp lệ")));
        }
        return status;
    }

    private Integer validateResidentLink(Integer residentId, String role, Integer currentUserId) {
        if (residentId == null) {
            return null;
        }
        if (!"RESIDENT".equals(role)) {
            throw new BusinessException("VALIDATION_ERROR", HttpStatus.BAD_REQUEST,
                    "Chỉ tài khoản cư dân mới được liên kết với nhân khẩu",
                    List.of(new ErrorResponse.FieldError("residentId", "chỉ dùng cho tài khoản cư dân")));
        }
        if (!residentRepository.existsById(residentId)) {
            throw new ResourceNotFoundException("Không tìm thấy nhân khẩu với id = " + residentId);
        }
        userRepository.findByResidentId(residentId).ifPresent(linked -> {
            if (!linked.getId().equals(currentUserId)) {
                throw duplicate("residentId", "Nhân khẩu đã được liên kết với tài khoản khác");
            }
        });
        return residentId;
    }

    private BusinessException duplicate(String field, String message) {
        return new BusinessException("DUPLICATE_CODE", HttpStatus.CONFLICT, message,
                List.of(new ErrorResponse.FieldError(field, message)));
    }

    private String normalize(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        return value.trim();
    }

    private UserDTO toDTO(UserEntity user) {
        return new UserDTO(
                user.getId(),
                user.getUsername(),
                user.getFullName(),
                user.getEmail(),
                user.getPhone(),
                user.getRole(),
                user.getStatus(),
                user.getResidentId(),
                user.getCreatedAt()
        );
    }
}
