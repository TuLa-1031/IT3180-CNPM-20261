package com.bluemoon.dto.user;

import jakarta.validation.constraints.NotBlank;

/** Yêu cầu khóa/mở khóa tài khoản. */
public record UserStatusRequest(
        @NotBlank(message = "Trạng thái không được để trống")
        String status
) {}
