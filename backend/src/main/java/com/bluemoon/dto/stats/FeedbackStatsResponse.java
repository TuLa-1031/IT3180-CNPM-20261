package com.bluemoon.dto.stats;

import java.util.List;

public record FeedbackStatsResponse(
        int year,
        Integer quarter,
        long total,
        List<StatusCount> byStatus,
        List<QuarterCount> byQuarter
) {
    public record StatusCount(String status, long count) {}
    public record QuarterCount(int quarter, long count) {}
}
