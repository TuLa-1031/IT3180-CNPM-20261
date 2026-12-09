package com.bluemoon.dto;

import com.bluemoon.entity.VehicleRegistrationEntity;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/**
 * Gửi yêu cầu đăng ký gửi xe. Ở Đợt 2 người gửi là MANAGER/ADMIN nên cần householdId;
 * khi mở cho cư dân (G3-D2) householdId lấy từ token, không nhận từ client.
 */
public record VehicleRegistrationRequest(
        @NotNull(message = "Chọn hộ gia đình") Integer householdId,
        @NotBlank(message = "Nhập biển số xe")
        @Size(max = 20, message = "Biển số tối đa 20 ký tự") String licensePlate,
        @NotNull(message = "Chọn loại xe") VehicleRegistrationEntity.VehicleType vehicleType,
        @Size(max = 50, message = "Hãng xe tối đa 50 ký tự") String brand,
        @NotBlank(message = "Nhập tên chủ xe")
        @Size(max = 100, message = "Tên chủ xe tối đa 100 ký tự") String ownerName
) {}
