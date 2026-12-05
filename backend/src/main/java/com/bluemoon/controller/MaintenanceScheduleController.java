package com.bluemoon.controller;

import com.bluemoon.dto.maintenance.MaintenanceScheduleRequest;
import com.bluemoon.dto.maintenance.MaintenanceScheduleResponse;
import com.bluemoon.service.MaintenanceScheduleService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;
import java.util.List;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/maintenance-schedules")
public class MaintenanceScheduleController {

    private final MaintenanceScheduleService maintenanceScheduleService;

    @GetMapping
    public ResponseEntity<List<MaintenanceScheduleResponse>> getAll(
            @RequestParam(required = false) Integer equipmentId,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to) {
        return ResponseEntity.ok(maintenanceScheduleService.findAll(equipmentId, from, to));
    }

    @PostMapping
    public ResponseEntity<MaintenanceScheduleResponse> create(
            @Valid @RequestBody MaintenanceScheduleRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(maintenanceScheduleService.create(request));
    }

    @PutMapping("/{id}")
    public ResponseEntity<MaintenanceScheduleResponse> update(
            @PathVariable Integer id,
            @Valid @RequestBody MaintenanceScheduleRequest request) {
        return ResponseEntity.ok(maintenanceScheduleService.update(id, request));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable Integer id) {
        maintenanceScheduleService.delete(id);
        return ResponseEntity.noContent().build();
    }
}
