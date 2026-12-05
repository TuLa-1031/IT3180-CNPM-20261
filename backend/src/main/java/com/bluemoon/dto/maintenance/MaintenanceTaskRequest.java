package com.bluemoon.dto.maintenance;

import com.bluemoon.enums.Priority;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;

public record MaintenanceTaskRequest(
        @NotNull(message = "Thiết bị không được để trống")
        Integer equipmentId,

        Integer scheduleId,

        Integer technicianId,

        @NotBlank(message = "Tiêu đề công việc không được để trống")
        @Size(max = 200, message = "Tiêu đề tối đa 200 ký tự")
        String title,

        String description,

        Priority priority,

        LocalDate startDate,

        LocalDate endDate,

        @Pattern(regexp = "PENDING|IN_PROGRESS|DONE|CANCELLED",
                message = "Trạng thái công việc phải là PENDING, IN_PROGRESS, DONE hoặc CANCELLED")
        String status,

        String result
) {}
