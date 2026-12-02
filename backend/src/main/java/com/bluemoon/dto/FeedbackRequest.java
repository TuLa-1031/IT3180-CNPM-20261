package com.bluemoon.dto;

import com.bluemoon.enums.FeedbackCategory;
import com.bluemoon.enums.Priority;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/**
 * Gửi phản ánh. Ở Đợt 1 người gửi là MANAGER/ADMIN nên cần householdId;
 * khi mở cho cư dân (G3-D1) householdId lấy từ token, không nhận từ client.
 */
public record FeedbackRequest(
        @NotNull(message = "Chọn hộ gửi phản ánh") Integer householdId,
        Integer residentId,
        FeedbackCategory category,
        Priority priority,
        @NotBlank(message = "Nhập nội dung phản ánh")
        @Size(max = 2000, message = "Nội dung tối đa 2000 ký tự") String content,
        @Size(max = 500, message = "Đường dẫn tệp tối đa 500 ký tự") String attachmentUrl
) {}
