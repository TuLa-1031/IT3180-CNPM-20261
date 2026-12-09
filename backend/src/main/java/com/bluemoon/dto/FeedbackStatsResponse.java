package com.bluemoon.dto;

import java.time.LocalDate;
import java.util.Map;

/** Số phản ánh theo trạng thái trong một quý; phản ánh đã gộp không được đếm. */
public record FeedbackStatsResponse(
        int year,
        int quarter,
        LocalDate from,
        LocalDate to,
        long total,
        Map<String, Long> byStatus
) {}
