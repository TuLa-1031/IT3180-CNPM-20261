package com.bluemoon.dto;

import com.bluemoon.entity.VehicleRegistrationEntity;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.time.LocalDate;

/** monthlyFee bỏ trống thì lấy theo loại xe (xe máy 70.000₫, ô tô 1.200.000₫). */
public record VehicleRequest(
        @NotNull(message = "Chọn hộ gia đình") Integer householdId,
        @NotNull(message = "Chọn loại xe") VehicleRegistrationEntity.VehicleType vehicleType,
        @NotBlank(message = "Nhập biển số xe")
        @Size(max = 20, message = "Biển số tối đa 20 ký tự") String licensePlate,
        @Size(max = 50, message = "Hãng xe tối đa 50 ký tự") String brand,
        @DecimalMin(value = "0", message = "Phí tháng không được âm") BigDecimal monthlyFee,
        LocalDate registeredDate,
        @Pattern(regexp = "ACTIVE|INACTIVE", message = "Trạng thái phải là ACTIVE hoặc INACTIVE") String status,
        String note
) {}
