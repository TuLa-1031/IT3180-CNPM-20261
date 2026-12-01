package com.bluemoon.dto.fee;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.time.LocalDate;

public record FeeRequest(
        @NotBlank(message = "Mã khoản thu không được để trống")
        @Size(max = 30, message = "Mã khoản thu tối đa 30 ký tự")
        String feeCode,

        @NotBlank(message = "Tên khoản thu không được để trống")
        @Size(max = 150, message = "Tên khoản thu tối đa 150 ký tự")
        String name,

        @NotBlank(message = "Loại phí không được để trống")
        @Pattern(regexp = "SERVICE|MANAGEMENT|CONTRIBUTION|PARKING|UTILITY",
                message = "Loại phí phải là SERVICE, MANAGEMENT, CONTRIBUTION, PARKING hoặc UTILITY")
        String feeType,

        @NotNull(message = "Cờ bắt buộc không được để trống")
        Boolean isMandatory,

        @NotBlank(message = "Cách tính không được để trống")
        @Pattern(regexp = "PER_AREA|FIXED|BY_VEHICLE|BY_USAGE|VOLUNTARY",
                message = "Cách tính phải là PER_AREA, FIXED, BY_VEHICLE, BY_USAGE hoặc VOLUNTARY")
        String calculationMethod,

        @NotNull(message = "Đơn giá không được để trống")
        @DecimalMin(value = "0.0", message = "Đơn giá không được âm")
        BigDecimal unitPrice,

        @Min(value = 1, message = "Tháng phải từ 1 đến 12")
        @Max(value = 12, message = "Tháng phải từ 1 đến 12")
        Integer billingMonth,

        @Min(value = 2000, message = "Năm không hợp lệ")
        @Max(value = 2100, message = "Năm không hợp lệ")
        Integer billingYear,

        LocalDate startDate,

        LocalDate dueDate,

        @Size(max = 2000, message = "Mô tả tối đa 2000 ký tự")
        String description,

        @Pattern(regexp = "OPEN|CLOSED", message = "Trạng thái phải là OPEN hoặc CLOSED")
        String status
) {}