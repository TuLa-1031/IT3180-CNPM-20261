package com.bluemoon.dto;

import java.time.LocalDateTime;

public record VehicleRegistrationResponse(
        Integer id,
        Integer householdId,
        String householdCode,
        String apartmentNumber,
        Integer vehicleId,
        String licensePlate,
        String vehicleType,
        String brand,
        String ownerName,
        String status,
        String rejectReason,
        Integer requestedBy,
        Integer processedBy,
        LocalDateTime processedAt,
        LocalDateTime createdAt
) {}
