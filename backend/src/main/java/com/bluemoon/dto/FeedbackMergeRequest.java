package com.bluemoon.dto;

import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;

import java.util.List;

/** Gộp các phản ánh trùng (ids) vào phản ánh đích (targetId). */
public record FeedbackMergeRequest(
        @NotEmpty(message = "Chọn ít nhất một phản ánh để gộp") List<@NotNull Integer> ids,
        @NotNull(message = "Chọn phản ánh đích") Integer targetId
) {}
