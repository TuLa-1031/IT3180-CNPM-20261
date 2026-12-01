package com.bluemoon.dto.utility;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;

public record UtilityBillRequest(
        @NotNull(message = "Hộ gia đình không được để trống")
        Integer householdId,

        Integer feeId,

        @NotBlank(message = "Dịch vụ không được để trống")
        @Pattern(regexp = "ELECTRICITY|WATER|INTERNET",
                message = "Dịch vụ phải là ELECTRICITY, WATER hoặc INTERNET")
        String serviceType,

        @NotNull(message = "Tháng không được để trống")
        @Min(value = 1, message = "Tháng phải từ 1 đến 12")
        @Max(value = 12, message = "Tháng phải từ 1 đến 12")
        Integer billingMonth,

        @NotNull(message = "Năm không được để trống")
        @Min(value = 2000, message = "Năm không hợp lệ")
        @Max(value = 2100, message = "Năm không hợp lệ")
        Integer billingYear,

        @NotNull(message = "Chỉ số trước không được để trống")
        @Min(value = 0, message = "Chỉ số không được âm")
        Integer previousIndex,

        @NotNull(message = "Chỉ số hiện tại không được để trống")
        @Min(value = 0, message = "Chỉ số không được âm")
        Integer currentIndex,

        @NotNull(message = "Thành tiền không được để trống")
        @DecimalMin(value = "0.0", message = "Thành tiền không được âm")
        BigDecimal totalAmount,

        @Size(max = 100, message = "Nhà cung cấp tối đa 100 ký tự")
        String providerName,

        @Size(max = 2000, message = "Ghi chú tối đa 2000 ký tự")
        String note
) {}