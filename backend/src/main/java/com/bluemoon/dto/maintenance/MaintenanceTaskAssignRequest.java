package com.bluemoon.dto.maintenance;

import jakarta.validation.constraints.NotNull;

public record MaintenanceTaskAssignRequest(
        @NotNull(message = "Kỹ thuật viên không được để trống")
        Integer technicianId
) {}
