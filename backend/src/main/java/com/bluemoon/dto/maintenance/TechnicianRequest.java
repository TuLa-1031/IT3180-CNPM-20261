package com.bluemoon.dto.maintenance;

import com.bluemoon.enums.TechnicianStatus;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record TechnicianRequest(
        @NotBlank(message = "Họ tên kỹ thuật viên không được để trống")
        @Size(max = 100, message = "Họ tên tối đa 100 ký tự")
        String fullName,

        @Size(max = 150, message = "Chuyên môn tối đa 150 ký tự")
        String specialty,

        @Size(max = 20, message = "Số điện thoại tối đa 20 ký tự")
        String phone,

        TechnicianStatus status,

        Integer userId
) {}
