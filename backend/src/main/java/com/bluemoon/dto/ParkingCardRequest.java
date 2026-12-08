package com.bluemoon.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/** Cấp thẻ mới cho một xe đã có; mã thẻ do hệ thống sinh. */
public record ParkingCardRequest(
        @NotNull(message = "Chọn xe cần cấp thẻ") Integer vehicleId,
        @Size(max = 1000, message = "Ghi chú tối đa 1000 ký tự") String note
) {}
