package com.bluemoon.controller;

import com.bluemoon.dto.FeedbackMergeRequest;
import com.bluemoon.dto.FeedbackRequest;
import com.bluemoon.dto.FeedbackRespondRequest;
import com.bluemoon.dto.FeedbackResponse;
import com.bluemoon.dto.FeedbackStatusRequest;
import com.bluemoon.dto.PageResponse;
import com.bluemoon.entity.FeedbackEntity;
import com.bluemoon.enums.FeedbackCategory;
import com.bluemoon.service.FeedbackService;
import com.bluemoon.service.ResidentScope;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/feedbacks")
public class FeedbackController {

    private final FeedbackService feedbackService;
    private final ResidentScope residentScope;

    @GetMapping
    @PreAuthorize("hasAnyRole('ADMIN','MANAGER','TECHNICIAN','RESIDENT')")
    public PageResponse<FeedbackResponse> list(
            @RequestParam(required = false) FeedbackEntity.Status status,
            @RequestParam(required = false) FeedbackCategory category,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            Authentication authentication) {
        if (ResidentScope.isResident(authentication)) {
            var scope = residentScope.of(authentication.getName());
            return feedbackService.listByResident(scope.residentId(), status, category, page, size);
        }
        return feedbackService.list(status, category, from, to, page, size);
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN','MANAGER','TECHNICIAN','RESIDENT')")
    public FeedbackResponse get(@PathVariable Integer id, Authentication authentication) {
        if (ResidentScope.isResident(authentication)) {
            return feedbackService.getOwned(id, residentScope.of(authentication.getName()).residentId());
        }
        return feedbackService.get(id);
    }

    @PostMapping
    @PreAuthorize("hasAnyRole('ADMIN','MANAGER','RESIDENT')")
    public ResponseEntity<FeedbackResponse> create(@Valid @RequestBody FeedbackRequest request,
                                                   Authentication authentication) {
        FeedbackRequest effective = request;
        if (ResidentScope.isResident(authentication)) {
            // Cư dân: hộ và người gửi lấy từ tài khoản, bỏ qua giá trị client gửi lên.
            var scope = residentScope.of(authentication.getName());
            effective = new FeedbackRequest(scope.householdId(), scope.residentId(), request.category(),
                    request.priority(), request.content(), request.attachmentUrl());
        }
        return ResponseEntity.status(HttpStatus.CREATED).body(feedbackService.create(effective));
    }

    @PatchMapping("/{id}/status")
    @PreAuthorize("hasAnyRole('ADMIN','MANAGER')")
    public FeedbackResponse changeStatus(@PathVariable Integer id,
                                         @Valid @RequestBody FeedbackStatusRequest request) {
        return feedbackService.changeStatus(id, request);
    }

    @PostMapping("/{id}/respond")
    @PreAuthorize("hasAnyRole('ADMIN','MANAGER')")
    public FeedbackResponse respond(@PathVariable Integer id,
                                    @Valid @RequestBody FeedbackRespondRequest request,
                                    Authentication authentication) {
        return feedbackService.respond(id, request, authentication.getName());
    }

    @PostMapping("/merge")
    @PreAuthorize("hasAnyRole('ADMIN','MANAGER')")
    public FeedbackResponse merge(@Valid @RequestBody FeedbackMergeRequest request) {
        return feedbackService.merge(request);
    }
}
