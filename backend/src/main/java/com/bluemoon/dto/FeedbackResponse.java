package com.bluemoon.dto;

import com.bluemoon.enums.FeedbackCategory;
import com.bluemoon.enums.Priority;

import java.time.LocalDateTime;

public record FeedbackResponse(
        Integer id,
        Integer householdId,
        String householdCode,
        String apartmentNumber,
        Integer residentId,
        String residentName,
        FeedbackCategory category,
        Priority priority,
        String content,
        String status,
        String response,
        Integer respondedBy,
        LocalDateTime respondedAt,
        Integer mergedIntoId,
        String attachmentUrl,
        LocalDateTime createdAt
) {}
