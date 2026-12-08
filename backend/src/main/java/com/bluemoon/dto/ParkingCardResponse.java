package com.bluemoon.dto;

import java.time.LocalDate;

public record ParkingCardResponse(
        Integer id,
        Integer vehicleId,
        String licensePlate,
        Integer householdId,
        String cardCode,
        String status,
        LocalDate issuedDate,
        String lockedReason,
        Integer replacedById,
        String note
) {}
