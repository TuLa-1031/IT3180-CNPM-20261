package com.bluemoon.service;

import com.bluemoon.dto.FeedbackMergeRequest;
import com.bluemoon.dto.FeedbackRequest;
import com.bluemoon.dto.FeedbackRespondRequest;
import com.bluemoon.dto.FeedbackStatusRequest;
import com.bluemoon.entity.UserEntity;
import com.bluemoon.repository.UserRepository;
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

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.anyIterable;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class FeedbackServiceTest {

    @Mock private FeedbackRepository feedbackRepository;
    @Mock private HouseholdRepository householdRepository;
    @Mock private ResidentRepository residentRepository;
    @Mock private UserRepository userRepository;

    private FeedbackService service;
    private HouseholdEntity household;

    @BeforeEach
    void setUp() {
        service = new FeedbackService(feedbackRepository, householdRepository, residentRepository, userRepository);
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
    void create_inactiveHousehold_throws409() {
        household.setStatus("MOVED_OUT");
        when(householdRepository.findById(1)).thenReturn(Optional.of(household));

        BusinessException ex = assertThrows(BusinessException.class, () -> service.create(request(null)));
        assertEquals("HOUSEHOLD_INACTIVE", ex.getCode());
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

    private FeedbackEntity feedback(FeedbackEntity.Status status) {
        FeedbackEntity f = new FeedbackEntity();
        f.setId(7);
        f.setHouseholdId(1);
        f.setContent("Thang máy kẹt");
        f.setStatus(status);
        when(feedbackRepository.findById(7)).thenReturn(Optional.of(f));
        return f;
    }

    private void echoSave() {
        when(feedbackRepository.save(any(FeedbackEntity.class))).thenAnswer(inv -> inv.getArgument(0));
    }

    @Test
    void changeStatus_fullFlow_newToInProgressToResolved() {
        FeedbackEntity f = feedback(FeedbackEntity.Status.NEW);
        echoSave();

        assertEquals("IN_PROGRESS",
                service.changeStatus(7, new FeedbackStatusRequest(FeedbackEntity.Status.IN_PROGRESS)).status());
        assertEquals("RESOLVED",
                service.changeStatus(7, new FeedbackStatusRequest(FeedbackEntity.Status.RESOLVED)).status());
        assertEquals(FeedbackEntity.Status.RESOLVED, f.getStatus());
    }

    @Test
    void changeStatus_skipInProgress_throws409() {
        feedback(FeedbackEntity.Status.NEW);

        BusinessException ex = assertThrows(BusinessException.class,
                () -> service.changeStatus(7, new FeedbackStatusRequest(FeedbackEntity.Status.RESOLVED)));
        assertEquals("FEEDBACK_INVALID_STATE", ex.getCode());
    }

    @Test
    void changeStatus_fromResolved_throws409() {
        feedback(FeedbackEntity.Status.RESOLVED);

        assertThrows(BusinessException.class,
                () -> service.changeStatus(7, new FeedbackStatusRequest(FeedbackEntity.Status.IN_PROGRESS)));
    }

    @Test
    void changeStatus_mergedFeedback_throws409() {
        FeedbackEntity f = feedback(FeedbackEntity.Status.NEW);
        f.setMergedIntoId(3);

        assertThrows(BusinessException.class,
                () -> service.changeStatus(7, new FeedbackStatusRequest(FeedbackEntity.Status.IN_PROGRESS)));
    }

    @Test
    void respond_storesResponderAndTime() {
        FeedbackEntity f = feedback(FeedbackEntity.Status.IN_PROGRESS);
        echoSave();
        UserEntity manager = new UserEntity();
        manager.setId(2);
        when(userRepository.findByUsername("manager")).thenReturn(Optional.of(manager));

        service.respond(7, new FeedbackRespondRequest("  Đã cử kỹ thuật  "), "manager");

        assertEquals("Đã cử kỹ thuật", f.getResponse());
        assertEquals(2, f.getRespondedBy());
        assertNotNull(f.getRespondedAt());
    }

    @Test
    void respond_unknownFeedback_throws404() {
        when(feedbackRepository.findById(404)).thenReturn(Optional.empty());

        assertThrows(ResourceNotFoundException.class,
                () -> service.respond(404, new FeedbackRespondRequest("x"), "manager"));
    }

    private FeedbackEntity entity(int id) {
        FeedbackEntity f = new FeedbackEntity();
        f.setId(id);
        f.setHouseholdId(1);
        f.setContent("Phản ánh " + id);
        return f;
    }

    @Test
    void merge_validRequest_setsMergedIntoIdOnSources() {
        FeedbackEntity target = entity(1);
        FeedbackEntity a = entity(2);
        FeedbackEntity b = entity(3);
        when(feedbackRepository.findById(1)).thenReturn(Optional.of(target));
        when(feedbackRepository.findAllById(anyIterable())).thenReturn(List.of(a, b));

        FeedbackResponse result = service.merge(new FeedbackMergeRequest(List.of(2, 3), 1));

        assertEquals(1, result.id());
        assertEquals(1, a.getMergedIntoId());
        assertEquals(1, b.getMergedIntoId());
        verify(feedbackRepository).saveAll(any());
    }

    @Test
    void merge_targetInsideIds_throws400() {
        BusinessException ex = assertThrows(BusinessException.class,
                () -> service.merge(new FeedbackMergeRequest(List.of(1, 2), 1)));
        assertEquals("VALIDATION_ERROR", ex.getCode());
    }

    @Test
    void merge_unknownSource_throws404() {
        when(feedbackRepository.findById(1)).thenReturn(Optional.of(entity(1)));
        when(feedbackRepository.findAllById(anyIterable())).thenReturn(List.of(entity(2)));

        assertThrows(ResourceNotFoundException.class,
                () -> service.merge(new FeedbackMergeRequest(List.of(2, 3), 1)));
    }

    @Test
    void merge_sourceAlreadyMerged_throws409() {
        FeedbackEntity merged = entity(2);
        merged.setMergedIntoId(9);
        when(feedbackRepository.findById(1)).thenReturn(Optional.of(entity(1)));
        when(feedbackRepository.findAllById(anyIterable())).thenReturn(List.of(merged));

        BusinessException ex = assertThrows(BusinessException.class,
                () -> service.merge(new FeedbackMergeRequest(List.of(2), 1)));
        assertEquals("FEEDBACK_INVALID_STATE", ex.getCode());
        verify(feedbackRepository, never()).saveAll(any());
    }

    @Test
    void create_withoutHouseholdId_throws400() {
        FeedbackRequest noHousehold = new FeedbackRequest(null, null, null, null, "Nội dung", null);

        BusinessException ex = assertThrows(BusinessException.class, () -> service.create(noHousehold));
        assertEquals("VALIDATION_ERROR", ex.getCode());
    }

    @Test
    void getOwned_ownFeedback_returnsIt() {
        FeedbackEntity f = new FeedbackEntity();
        f.setId(7);
        f.setHouseholdId(1);
        f.setResidentId(5);
        f.setStatus(FeedbackEntity.Status.NEW);
        when(feedbackRepository.findById(7)).thenReturn(Optional.of(f));

        assertEquals(7, service.getOwned(7, 5).id());
    }

    @Test
    void getOwned_otherResidentsFeedback_throws404() {
        FeedbackEntity f = new FeedbackEntity();
        f.setId(7);
        f.setHouseholdId(1);
        f.setResidentId(5);
        f.setStatus(FeedbackEntity.Status.NEW);
        when(feedbackRepository.findById(7)).thenReturn(Optional.of(f));

        assertThrows(ResourceNotFoundException.class, () -> service.getOwned(7, 99));
    }

    @Test
    void listByResident_queriesOnlyThatResident() {
        when(feedbackRepository.searchByResident(eq(5), any(), any(), any(org.springframework.data.domain.Pageable.class)))
                .thenReturn(org.springframework.data.domain.Page.empty());

        assertEquals(0, service.listByResident(5, null, null, 0, 20).getTotalElements());
        verify(feedbackRepository).searchByResident(eq(5), any(), any(), any(org.springframework.data.domain.Pageable.class));
        verify(feedbackRepository, never()).search(any(), any(), any(), any(), any());
    }
}
