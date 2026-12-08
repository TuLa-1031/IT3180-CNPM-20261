package com.bluemoon.dto;

import jakarta.validation.constraints.Size;

public record ParkingCardLockRequest(
        @Size(max = 500, message = "Lý do tối đa 500 ký tự") String reason
) {}
