package com.bluemoon.dto.maintenance;

import com.bluemoon.enums.MaintenanceFrequency;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;

import java.time.LocalDate;

public record MaintenanceScheduleRequest(
        @NotNull(message = "Thiết bị không được để trống")
        Integer equipmentId,

        @NotNull(message = "Ngày bảo trì không được để trống")
        LocalDate plannedDate,

        MaintenanceFrequency frequency,

        String note,

        @Pattern(regexp = "PLANNED|DONE|CANCELLED",
                message = "Trạng thái lịch phải là PLANNED, DONE hoặc CANCELLED")
        String status
) {}
