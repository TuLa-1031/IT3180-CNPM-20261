package com.bluemoon.dto.stats;

public record MaintenanceStatsResponse(
        long pending,
        long inProgress,
        long done,
        long cancelled,
        long equipmentActive,
        long equipmentBroken,
        long equipmentMaintenance
) {}
