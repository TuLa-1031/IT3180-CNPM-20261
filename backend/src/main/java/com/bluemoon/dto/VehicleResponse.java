package com.bluemoon.dto;

import java.math.BigDecimal;
import java.time.LocalDate;

/** Giữ nguyên tên trường JSON của endpoint cũ (GET /api/vehicles) và thêm householdCode. */
public record VehicleResponse(
        Integer id,
        Integer householdId,
        String householdCode,
        String ownerName,
        String vehicleType,
        String licensePlate,
        String brand,
        BigDecimal monthlyFee,
        LocalDate registeredDate,
        String status,
        String note
) {}
