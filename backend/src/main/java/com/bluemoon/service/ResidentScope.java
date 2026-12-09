package com.bluemoon.service;

import com.bluemoon.entity.ResidentEntity;
import com.bluemoon.exception.BusinessException;
import com.bluemoon.exception.ResourceNotFoundException;
import com.bluemoon.repository.ResidentRepository;
import com.bluemoon.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Component;

/**
 * Xác định cư dân và hộ của người đang đăng nhập (UC03, UC05).
 * Cư dân không gửi householdId/residentId lên: server lấy từ tài khoản (users.resident_id).
 */
@Component
@RequiredArgsConstructor
public class ResidentScope {

    public record Scope(Integer residentId, Integer householdId) {}

    private final UserRepository userRepository;
    private final ResidentRepository residentRepository;

    public static boolean isResident(Authentication authentication) {
        return authentication != null && authentication.getAuthorities().stream()
                .anyMatch(a -> "ROLE_RESIDENT".equals(a.getAuthority()));
    }

    public Scope of(String username) {
        var user = userRepository.findByUsername(username)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy tài khoản " + username));
        if (user.getResidentId() == null) {
            throw new BusinessException("VALIDATION_ERROR", HttpStatus.BAD_REQUEST,
                    "Tài khoản chưa được liên kết với nhân khẩu");
        }
        ResidentEntity resident = residentRepository.findById(user.getResidentId())
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy nhân khẩu"));
        return new Scope(resident.getId(), resident.getHouseholdId());
    }
}
