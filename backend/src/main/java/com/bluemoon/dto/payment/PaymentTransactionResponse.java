package com.bluemoon.dto.payment;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record PaymentTransactionResponse(
        Integer id,
        Integer paymentId,
        BigDecimal amount,
        String method,
        LocalDateTime paidAt,
        String status,
        Integer recordedBy,
        Integer approvedBy,
        LocalDateTime approvedAt,
        String note,
        LocalDateTime createdAt,
        String transactionCode
) {}