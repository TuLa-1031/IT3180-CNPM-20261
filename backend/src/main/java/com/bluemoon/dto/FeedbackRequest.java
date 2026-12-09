package com.bluemoon.dto;

import com.bluemoon.enums.FeedbackCategory;
import com.bluemoon.enums.Priority;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * Gửi phản ánh. MANAGER/ADMIN phải gửi householdId; cư dân thì bỏ trống,
 * server lấy hộ và nhân khẩu từ tài khoản đăng nhập (xem ResidentScope).
 */
public record FeedbackRequest(
        Integer householdId,
        Integer residentId,
        FeedbackCategory category,
        Priority priority,
        @NotBlank(message = "Nhập nội dung phản ánh")
        @Size(max = 2000, message = "Nội dung tối đa 2000 ký tự") String content,
        @Size(max = 500, message = "Đường dẫn tệp tối đa 500 ký tự") String attachmentUrl
) {}
