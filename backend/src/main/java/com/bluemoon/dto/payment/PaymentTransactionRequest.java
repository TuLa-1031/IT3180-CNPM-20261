package com.bluemoon.dto.payment;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;

public record PaymentTransactionRequest(
        @NotNull(message = "Số tiền không được để trống")
        @DecimalMin(value = "0.0", inclusive = false, message = "Số tiền phải lớn hơn 0")
        BigDecimal amount,

        @NotBlank(message = "Phương thức không được để trống")
        @Pattern(regexp = "CASH|BANK_TRANSFER",
                message = "Phương thức phải là CASH hoặc BANK_TRANSFER")
        String method,

        @Size(max = 2000, message = "Ghi chú tối đa 2000 ký tự")
        String note
) {}