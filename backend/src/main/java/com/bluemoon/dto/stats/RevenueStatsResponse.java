package com.bluemoon.dto.stats;

import java.math.BigDecimal;
import java.util.List;

public record RevenueStatsResponse(
        int year,
        BigDecimal totalDue,
        BigDecimal totalPaid,
        List<MonthPoint> months
) {
    public record MonthPoint(int month, BigDecimal due, BigDecimal paid) {}
}
