package com.bluemoon.controller;

import com.bluemoon.dto.stats.DebtStatsResponse;
import com.bluemoon.dto.stats.FeedbackStatsResponse;
import com.bluemoon.dto.stats.MaintenanceStatsResponse;
import com.bluemoon.dto.stats.ResidentStatsResponse;
import com.bluemoon.dto.stats.RevenueStatsResponse;
import com.bluemoon.dto.stats.StatsOverviewResponse;
import com.bluemoon.service.StatsService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/stats")
@PreAuthorize("hasAnyRole('ADMIN','MANAGER','ACCOUNTANT')")
public class StatsController {

    private final StatsService statsService;

    @GetMapping("/overview")
    public ResponseEntity<StatsOverviewResponse> overview() {
        return ResponseEntity.ok(statsService.overview());
    }

    @GetMapping("/revenue")
    public ResponseEntity<RevenueStatsResponse> revenue(
            @RequestParam(required = false) Integer year) {
        return ResponseEntity.ok(statsService.revenue(year));
    }

    @GetMapping("/debts")
    public ResponseEntity<DebtStatsResponse> debts() {
        return ResponseEntity.ok(statsService.debts());
    }

    @GetMapping("/feedbacks")
    public ResponseEntity<FeedbackStatsResponse> feedbacks(
            @RequestParam(required = false) Integer year,
            @RequestParam(required = false) Integer quarter) {
        return ResponseEntity.ok(statsService.feedbacks(year, quarter));
    }

    @GetMapping("/maintenance")
    public ResponseEntity<MaintenanceStatsResponse> maintenance() {
        return ResponseEntity.ok(statsService.maintenance());
    }

    @GetMapping("/residents")
    public ResponseEntity<ResidentStatsResponse> residents() {
        return ResponseEntity.ok(statsService.residents());
    }
}
