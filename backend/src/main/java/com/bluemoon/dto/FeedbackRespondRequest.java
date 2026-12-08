package com.bluemoon.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record FeedbackRespondRequest(
        @NotBlank(message = "Nhập nội dung phản hồi")
        @Size(max = 2000, message = "Phản hồi tối đa 2000 ký tự") String response
) {}
