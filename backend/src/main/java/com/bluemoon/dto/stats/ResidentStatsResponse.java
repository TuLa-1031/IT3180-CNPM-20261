package com.bluemoon.dto.stats;

public record ResidentStatsResponse(
        long households,
        long activeHouseholds,
        long movedOutHouseholds,
        long residents,
        long permanent,
        long temporaryResidence,
        long temporaryAbsence,
        long movedOutResidents
) {}
