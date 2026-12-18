package com.bluemoon.dto.user;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** Dữ liệu ADMIN gửi khi cập nhật một tài khoản; mật khẩu bỏ trống nghĩa là giữ nguyên. */
public record UserUpdateRequest(
        @NotBlank(message = "Họ và tên không được để trống")
        @Size(max = 100, message = "Họ và tên tối đa 100 ký tự")
        String fullName,

        @Email(message = "Email không hợp lệ")
        @Size(max = 100, message = "Email tối đa 100 ký tự")
        String email,

        @Size(max = 20, message = "Số điện thoại tối đa 20 ký tự")
        String phone,

        @NotBlank(message = "Vai trò không được để trống")
        String role,

        String status,
        Integer residentId,

        @Size(min = 6, max = 100, message = "Mật khẩu phải có từ 6 đến 100 ký tự")
        String password
) {}
