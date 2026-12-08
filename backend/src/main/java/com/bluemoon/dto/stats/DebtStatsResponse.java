package com.bluemoon.dto.stats;

import java.math.BigDecimal;
import java.util.List;

public record DebtStatsResponse(
        BigDecimal totalDebt,
        List<DebtItem> items
) {
    public record DebtItem(
            Integer feeId,
            String feeCode,
            String feeName,
            BigDecimal due,
            BigDecimal paid,
            BigDecimal debt
    ) {}
}
