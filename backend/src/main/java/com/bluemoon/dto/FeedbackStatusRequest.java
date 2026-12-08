package com.bluemoon.dto;

import com.bluemoon.entity.FeedbackEntity;
import jakarta.validation.constraints.NotNull;

public record FeedbackStatusRequest(
        @NotNull(message = "Chọn trạng thái mới") FeedbackEntity.Status status
) {}
