package com.bluemoon.dto.fee;

import java.math.BigDecimal;

/** Công nợ của một hộ theo khoản thu: phải thu − đã thu. */
public record FeeDebtResponse(
        Integer paymentId,
        Integer householdId,
        String householdCode,
        String ownerName,
        BigDecimal amountDue,
        BigDecimal amountPaid,
        BigDecimal debt,
        String status
) {}