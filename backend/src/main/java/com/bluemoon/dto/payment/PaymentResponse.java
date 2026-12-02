package com.bluemoon.dto.payment;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record PaymentResponse(
        Integer id,
        Integer householdId,
        String householdCode,
        String ownerName,
        Integer feeId,
        String feeName,
        BigDecimal amountDue,
        BigDecimal amountPaid,
        LocalDateTime paymentDate,
        String paymentMethod,
        String status,
        Integer collectedBy,
        String note,
        LocalDateTime createdAt,
        LocalDateTime updatedAt
) {}