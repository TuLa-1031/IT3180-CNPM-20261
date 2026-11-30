package com.bluemoon.service;

import com.bluemoon.dto.FeedbackRequest;
import com.bluemoon.dto.FeedbackResponse;
import com.bluemoon.dto.PageResponse;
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
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;

@Service
@RequiredArgsConstructor
public class FeedbackService {

    static final int DEFAULT_SIZE = 20;
    static final int MAX_SIZE = 100;

    private final FeedbackRepository feedbackRepository;
    private final HouseholdRepository householdRepository;
    private final ResidentRepository residentRepository;

    @Transactional
    public FeedbackResponse create(FeedbackRequest request) {
        HouseholdEntity household = householdRepository.findById(request.householdId())
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy hộ gia đình"));
        if (!"ACTIVE".equals(household.getStatus())) {
            throw new BusinessException("VALIDATION_ERROR", HttpStatus.BAD_REQUEST,
                    "Hộ gia đình không còn hoạt động");
        }

        ResidentEntity resident = null;
        if (request.residentId() != null) {
            resident = residentRepository.findById(request.residentId())
                    .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy cư dân"));
            if (!household.getId().equals(resident.getHouseholdId())) {
                throw new BusinessException("VALIDATION_ERROR", HttpStatus.BAD_REQUEST,
                        "Cư dân không thuộc hộ đã chọn");
            }
        }

        FeedbackEntity entity = new FeedbackEntity();
        entity.setHouseholdId(household.getId());
        entity.setResidentId(request.residentId());
        entity.setCategory(request.category() != null ? request.category() : FeedbackCategory.OTHER);
        entity.setPriority(request.priority() != null ? request.priority() : Priority.MEDIUM);
        entity.setContent(request.content().trim());
        entity.setAttachmentUrl(blankToNull(request.attachmentUrl()));
        entity.setStatus(FeedbackEntity.Status.NEW);

        return toResponse(feedbackRepository.save(entity), household, resident);
    }

    @Transactional(readOnly = true)
    public PageResponse<FeedbackResponse> list(FeedbackEntity.Status status, FeedbackCategory category,
                                               LocalDate from, LocalDate to, int page, int size) {
        int safeSize = size <= 0 ? DEFAULT_SIZE : Math.min(size, MAX_SIZE);
        int safePage = Math.max(page, 0);
        LocalDateTime fromTime = from != null ? from.atStartOfDay() : null;
        LocalDateTime toTime = to != null ? to.plusDays(1).atStartOfDay() : null;

        Page<FeedbackEntity> result = feedbackRepository.search(
                status, category, fromTime, toTime, PageRequest.of(safePage, safeSize));

        return new PageResponse<>(
                result.getContent().stream().map(this::toResponse).toList(),
                result.getNumber(), result.getSize(), result.getTotalElements(), result.getTotalPages());
    }

    @Transactional(readOnly = true)
    public FeedbackResponse get(Integer id) {
        return toResponse(findOrThrow(id));
    }

    private FeedbackEntity findOrThrow(Integer id) {
        return feedbackRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy phản ánh"));
    }

    private FeedbackResponse toResponse(FeedbackEntity f) {
        HouseholdEntity household = householdRepository.findById(f.getHouseholdId()).orElse(null);
        ResidentEntity resident = f.getResidentId() == null ? null
                : residentRepository.findById(f.getResidentId()).orElse(null);
        return toResponse(f, household, resident);
    }

    private FeedbackResponse toResponse(FeedbackEntity f, HouseholdEntity household, ResidentEntity resident) {
        return new FeedbackResponse(
                f.getId(), f.getHouseholdId(),
                household != null ? household.getHouseholdCode() : null,
                household != null ? household.getApartmentNumber() : null,
                f.getResidentId(),
                resident != null ? resident.getFullName() : null,
                f.getCategory(), f.getPriority(), f.getContent(), f.getStatus().name(),
                f.getResponse(), f.getRespondedBy(), f.getRespondedAt(),
                f.getMergedIntoId(), f.getAttachmentUrl(), f.getCreatedAt());
    }

    private static String blankToNull(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }
}
