package com.bluemoon.dto.maintenance;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;

public record EquipmentRequest(
        @NotBlank(message = "Tên thiết bị không được để trống")
        @Size(max = 150, message = "Tên thiết bị tối đa 150 ký tự")
        String name,

        @Size(max = 255, message = "Vị trí tối đa 255 ký tự")
        String location,

        @NotBlank(message = "Trạng thái thiết bị không được để trống")
        @Pattern(regexp = "ACTIVE|BROKEN|MAINTENANCE",
                message = "Trạng thái thiết bị phải là ACTIVE, BROKEN hoặc MAINTENANCE")
        String status,

        LocalDate installedAt,

        String note
) {}
