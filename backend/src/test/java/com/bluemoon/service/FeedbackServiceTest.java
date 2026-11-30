package com.bluemoon.service;

import com.bluemoon.dto.FeedbackRequest;
import com.bluemoon.dto.FeedbackResponse;
import com.bluemoon.entity.FeedbackEntity;
import com.bluemoon.entity.HouseholdEntity;
import com.bluemoon.entity.ResidentEntity;
import com.bluemoon.enums.FeedbackCategory;
import com.bluemoon.enums.Priority;
import com.bluemoon.exception.BusinessException;
import com.bluemoon.exception.ResourceNotFoundException;
import com.bluemoon.repository.FeedbackRepository;
import com.bluemoon.repository.HouseholdRepository;
import com.bluemoon.repository.ResidentRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class FeedbackServiceTest {

    @Mock private FeedbackRepository feedbackRepository;
    @Mock private HouseholdRepository householdRepository;
    @Mock private ResidentRepository residentRepository;

    private FeedbackService service;
    private HouseholdEntity household;

    @BeforeEach
    void setUp() {
        service = new FeedbackService(feedbackRepository, householdRepository, residentRepository);
        household = new HouseholdEntity();
        household.setId(1);
        household.setHouseholdCode("BM-0601");
        household.setApartmentNumber("601");
        household.setStatus("ACTIVE");
    }

    private FeedbackRequest request(Integer residentId) {
        return new FeedbackRequest(1, residentId, null, null, "  Thang máy kẹt  ", null);
    }

    @Test
    void create_validRequest_defaultsToNewOtherMedium() {
        when(householdRepository.findById(1)).thenReturn(Optional.of(household));
        when(feedbackRepository.save(any(FeedbackEntity.class))).thenAnswer(inv -> {
            FeedbackEntity f = inv.getArgument(0);
            f.setId(50);
            return f;
        });

        FeedbackResponse created = service.create(request(null));

        assertEquals(50, created.id());
        assertEquals("NEW", created.status());
        assertEquals(FeedbackCategory.OTHER, created.category());
        assertEquals(Priority.MEDIUM, created.priority());
        assertEquals("Thang máy kẹt", created.content());
        assertEquals("BM-0601", created.householdCode());
    }

    @Test
    void create_unknownHousehold_throws404() {
        when(householdRepository.findById(1)).thenReturn(Optional.empty());

        assertThrows(ResourceNotFoundException.class, () -> service.create(request(null)));
        verify(feedbackRepository, never()).save(any());
    }

    @Test
    void create_inactiveHousehold_throws400() {
        household.setStatus("MOVED_OUT");
        when(householdRepository.findById(1)).thenReturn(Optional.of(household));

        BusinessException ex = assertThrows(BusinessException.class, () -> service.create(request(null)));
        assertEquals("VALIDATION_ERROR", ex.getCode());
    }

    @Test
    void create_residentOfAnotherHousehold_throws400() {
        ResidentEntity stranger = new ResidentEntity();
        stranger.setId(30);
        stranger.setHouseholdId(2);
        when(householdRepository.findById(1)).thenReturn(Optional.of(household));
        when(residentRepository.findById(30)).thenReturn(Optional.of(stranger));

        BusinessException ex = assertThrows(BusinessException.class, () -> service.create(request(30)));
        assertEquals("VALIDATION_ERROR", ex.getCode());
        verify(feedbackRepository, never()).save(any());
    }

    @Test
    void get_unknownId_throws404() {
        when(feedbackRepository.findById(404)).thenReturn(Optional.empty());

        assertThrows(ResourceNotFoundException.class, () -> service.get(404));
    }
}
