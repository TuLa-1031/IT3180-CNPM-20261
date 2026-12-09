package com.bluemoon.controller;

import com.bluemoon.dto.FeedbackStatsResponse;
import com.bluemoon.service.FeedbackService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** GET /api/stats/feedbacks?year&quarter — thống kê phản ánh theo quý (spec UC03). */
@RestController
@RequiredArgsConstructor
@RequestMapping("/api/stats/feedbacks")
public class FeedbackStatsController {

    private final FeedbackService feedbackService;

    @GetMapping
    @PreAuthorize("hasAnyRole('ADMIN','MANAGER','ACCOUNTANT')")
    public FeedbackStatsResponse stats(@RequestParam(required = false) Integer year,
                                       @RequestParam(required = false) Integer quarter) {
        return feedbackService.statsByQuarter(year, quarter);
    }
}
