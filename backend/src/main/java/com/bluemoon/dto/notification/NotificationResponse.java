package com.bluemoon.dto.notification;

import java.time.LocalDateTime;

public record NotificationResponse(
        Integer id,
        String type,
        String title,
        String content,
        String link,
        Boolean isRead,
        LocalDateTime createdAt
) {}
