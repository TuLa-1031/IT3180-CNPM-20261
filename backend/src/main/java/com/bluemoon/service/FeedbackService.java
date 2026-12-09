package com.bluemoon.service;

import com.bluemoon.dto.FeedbackMergeRequest;
import com.bluemoon.dto.FeedbackRequest;
import com.bluemoon.dto.FeedbackStatsResponse;
import com.bluemoon.dto.FeedbackRespondRequest;
import com.bluemoon.dto.FeedbackStatusRequest;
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
import com.bluemoon.repository.UserRepository;
import com.bluemoon.entity.UserEntity;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

@Service
@RequiredArgsConstructor
public class FeedbackService {

    static final int DEFAULT_SIZE = 20;
    static final int MAX_SIZE = 100;

    private final FeedbackRepository feedbackRepository;
    private final HouseholdRepository householdRepository;
    private final ResidentRepository residentRepository;
    private final UserRepository userRepository;

    @Transactional
    public FeedbackResponse create(FeedbackRequest request) {
        HouseholdEntity household = householdRepository.findById(request.householdId())
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy hộ gia đình"));
        if (!"ACTIVE".equals(household.getStatus())) {
            throw new BusinessException("HOUSEHOLD_INACTIVE", HttpStatus.CONFLICT,
                    "Hộ gia đình đã chuyển đi, không thể gửi phản ánh");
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

    /** Luồng hợp lệ: NEW → IN_PROGRESS → RESOLVED/REJECTED (spec §3 UC03). */
    @Transactional
    public FeedbackResponse changeStatus(Integer id, FeedbackStatusRequest request) {
        FeedbackEntity feedback = findOrThrow(id);
        ensureNotMerged(feedback);
        FeedbackEntity.Status target = request.status();
        if (!canTransition(feedback.getStatus(), target)) {
            throw new BusinessException("FEEDBACK_INVALID_STATE", HttpStatus.CONFLICT,
                    "Không thể chuyển phản ánh từ " + feedback.getStatus() + " sang " + target);
        }
        feedback.setStatus(target);
        return toResponse(feedbackRepository.save(feedback));
    }

    /** Lưu nội dung trả lời cùng người trả lời và thời điểm trả lời. */
    @Transactional
    public FeedbackResponse respond(Integer id, FeedbackRespondRequest request, String username) {
        FeedbackEntity feedback = findOrThrow(id);
        ensureNotMerged(feedback);
        UserEntity user = userRepository.findByUsername(username)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy tài khoản " + username));
        feedback.setResponse(request.response().trim());
        feedback.setRespondedBy(user.getId());
        feedback.setRespondedAt(LocalDateTime.now());
        return toResponse(feedbackRepository.save(feedback));
    }

    /** Gộp các phản ánh trùng vào phản ánh đích; trả về phản ánh đích. */
    @Transactional
    public FeedbackResponse merge(FeedbackMergeRequest request) {
        Integer targetId = request.targetId();
        Set<Integer> ids = new LinkedHashSet<>(request.ids());
        if (ids.contains(targetId)) {
            throw new BusinessException("VALIDATION_ERROR", HttpStatus.BAD_REQUEST,
                    "Phản ánh đích không được nằm trong danh sách cần gộp");
        }
        FeedbackEntity target = findOrThrow(targetId);
        ensureNotMerged(target);

        List<FeedbackEntity> sources = feedbackRepository.findAllById(ids);
        if (sources.size() != ids.size()) {
            throw new ResourceNotFoundException("Có phản ánh cần gộp không tồn tại");
        }
        sources.forEach(this::ensureNotMerged);
        sources.forEach(source -> source.setMergedIntoId(targetId));
        feedbackRepository.saveAll(sources);
        return toResponse(target);
    }

    /** Đếm phản ánh theo trạng thái trong một quý; mặc định là quý hiện tại. */
    @Transactional(readOnly = true)
    public FeedbackStatsResponse statsByQuarter(Integer year, Integer quarter) {
        LocalDate today = LocalDate.now();
        int y = year != null ? year : today.getYear();
        int q = quarter != null ? quarter : (today.getMonthValue() - 1) / 3 + 1;
        if (y < 2000 || y > 2100 || q < 1 || q > 4) {
            throw new BusinessException("VALIDATION_ERROR", HttpStatus.BAD_REQUEST,
                    "Năm hoặc quý không hợp lệ (quý từ 1 đến 4)");
        }
        LocalDate from = LocalDate.of(y, (q - 1) * 3 + 1, 1);
        LocalDate toExclusive = from.plusMonths(3);

        Map<String, Long> byStatus = new LinkedHashMap<>();
        for (FeedbackEntity.Status status : FeedbackEntity.Status.values()) {
            byStatus.put(status.name(), 0L);
        }
        long total = 0;
        for (Object[] row : feedbackRepository.countByStatusBetween(
                from.atStartOfDay(), toExclusive.atStartOfDay())) {
            long count = ((Number) row[1]).longValue();
            byStatus.put(((FeedbackEntity.Status) row[0]).name(), count);
            total += count;
        }
        return new FeedbackStatsResponse(y, q, from, toExclusive.minusDays(1), total, byStatus);
    }

    static boolean canTransition(FeedbackEntity.Status from, FeedbackEntity.Status to) {
        return (from == FeedbackEntity.Status.NEW && to == FeedbackEntity.Status.IN_PROGRESS)
                || (from == FeedbackEntity.Status.IN_PROGRESS
                && (to == FeedbackEntity.Status.RESOLVED || to == FeedbackEntity.Status.REJECTED));
    }

    private void ensureNotMerged(FeedbackEntity feedback) {
        if (feedback.getMergedIntoId() != null) {
            throw new BusinessException("FEEDBACK_INVALID_STATE", HttpStatus.CONFLICT,
                    "Phản ánh đã được gộp vào phản ánh khác");
        }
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
