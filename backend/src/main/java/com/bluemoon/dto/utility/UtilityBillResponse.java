package com.bluemoon.dto.utility;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record UtilityBillResponse(
        Integer id,
        Integer householdId,
        String householdCode,
        Integer feeId,
        String serviceType,
        Integer billingMonth,
        Integer billingYear,
        Integer previousIndex,
        Integer currentIndex,
        Integer usageAmount,
        BigDecimal totalAmount,
        String providerName,
        String paymentStatus,
        LocalDateTime paidAt,
        String note,
        LocalDateTime createdAt,
        LocalDateTime updatedAt
) {}