package com.bluemoon.dto.maintenance;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;

public record MaintenanceTaskStatusRequest(
        @NotBlank(message = "Trạng thái công việc không được để trống")
        @Pattern(regexp = "PENDING|IN_PROGRESS|DONE|CANCELLED",
                message = "Trạng thái công việc phải là PENDING, IN_PROGRESS, DONE hoặc CANCELLED")
        String status,

        String result
) {}
