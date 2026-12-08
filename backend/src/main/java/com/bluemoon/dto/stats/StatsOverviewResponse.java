package com.bluemoon.dto.stats;

import java.math.BigDecimal;

public record StatsOverviewResponse(
        int year,
        int month,
        long households,
        long residents,
        BigDecimal totalDue,
        BigDecimal totalPaid,
        BigDecimal totalDebt,
        long unpaidPayments,
        long newFeedbacks,
        long openFeedbacks,
        long pendingTasks,
        BigDecimal currentMonthDue,
        BigDecimal currentMonthPaid
) {}
