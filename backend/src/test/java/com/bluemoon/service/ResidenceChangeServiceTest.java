package com.bluemoon.service;

import com.bluemoon.dto.change.ResidenceChangeRequest;
import com.bluemoon.entity.HouseholdEntity;
import com.bluemoon.entity.ResidentEntity;
import com.bluemoon.entity.ResidenceChangeEntity;
import com.bluemoon.repository.HouseholdRepository;
import com.bluemoon.repository.ResidenceChangeRepository;
import com.bluemoon.repository.ResidentRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ResidenceChangeServiceTest {

    @Mock private ResidenceChangeRepository residenceChangeRepository;
    @Mock private ResidentRepository residentRepository;
    @Mock private HouseholdRepository householdRepository;

    private ResidenceChangeService service;
    private ResidentEntity movingResident;
    private HouseholdEntity household;

    @BeforeEach
    void setUp() {
        service = new ResidenceChangeService(
                residenceChangeRepository, residentRepository, householdRepository);

        movingResident = resident(1, "PERMANENT");
        household = new HouseholdEntity();
        household.setId(1);
        household.setStatus("ACTIVE");

        when(residentRepository.existsById(1)).thenReturn(true);
        when(householdRepository.existsById(1)).thenReturn(true);
        when(residentRepository.findById(1)).thenReturn(Optional.of(movingResident));
        when(householdRepository.findById(1)).thenReturn(Optional.of(household));
        when(residentRepository.save(any(ResidentEntity.class))).thenAnswer(invocation -> invocation.getArgument(0));
        when(householdRepository.save(any(HouseholdEntity.class))).thenAnswer(invocation -> invocation.getArgument(0));
        when(residenceChangeRepository.save(any(ResidenceChangeEntity.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));
    }

    @Test
    void moveOut_keepsHouseholdActiveWhenAnotherPermanentResidentRemains() {
        ResidentEntity remainingResident = resident(2, "PERMANENT");
        when(residentRepository.findByHouseholdId(1)).thenReturn(List.of(movingResident, remainingResident));

        service.create(moveOutRequest());

        assertEquals("MOVED_OUT", movingResident.getResidenceStatus());
        assertEquals("ACTIVE", household.getStatus());
    }

    @Test
    void moveOut_keepsHouseholdActiveWhenTemporaryResidentRemains() {
        ResidentEntity remainingResident = resident(2, "TEMPORARY_RESIDENCE");
        when(residentRepository.findByHouseholdId(1)).thenReturn(List.of(movingResident, remainingResident));

        service.create(moveOutRequest());

        assertEquals("ACTIVE", household.getStatus());
    }

    @Test
    void moveOut_marksHouseholdMovedOutWhenNoCurrentResidentsRemain() {
        ResidentEntity temporarilyAbsentResident = resident(2, "TEMPORARY_ABSENCE");
        when(residentRepository.findByHouseholdId(1))
                .thenReturn(List.of(movingResident, temporarilyAbsentResident));

        service.create(moveOutRequest());

        assertEquals("MOVED_OUT", household.getStatus());
    }

    private ResidenceChangeRequest moveOutRequest() {
        return new ResidenceChangeRequest(
                1, 1, "MOVE_OUT", LocalDate.of(2026, 12, 9), null, null, null);
    }

    private ResidentEntity resident(Integer id, String residenceStatus) {
        ResidentEntity resident = new ResidentEntity();
        resident.setId(id);
        resident.setHouseholdId(1);
        resident.setResidenceStatus(residenceStatus);
        return resident;
    }
}
