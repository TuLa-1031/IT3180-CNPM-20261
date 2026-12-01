package com.bluemoon.dto.fee;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

public record FeeResponse(
        Integer id,
        String feeCode,
        String name,
        String feeType,
        Boolean isMandatory,
        String calculationMethod,
        BigDecimal unitPrice,
        Integer billingMonth,
        Integer billingYear,
        LocalDate startDate,
        LocalDate dueDate,
        String description,
        String status,
        Integer createdBy,
        LocalDateTime createdAt,
        LocalDateTime updatedAt
) {}