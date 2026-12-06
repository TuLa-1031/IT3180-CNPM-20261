package com.bluemoon.controller;

import com.bluemoon.dto.maintenance.MaintenanceTaskAssignRequest;
import com.bluemoon.dto.maintenance.MaintenanceTaskRequest;
import com.bluemoon.dto.maintenance.MaintenanceTaskResponse;
import com.bluemoon.dto.maintenance.MaintenanceTaskStatusRequest;
import com.bluemoon.service.MaintenanceTaskService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/maintenance-tasks")
public class MaintenanceTaskController {

    private final MaintenanceTaskService maintenanceTaskService;

    @GetMapping
    public ResponseEntity<List<MaintenanceTaskResponse>> getAll(
            Authentication authentication,
            @RequestParam(required = false) Integer technicianId,
            @RequestParam(required = false) String status) {
        String username = authentication == null ? null : authentication.getName();
        return ResponseEntity.ok(maintenanceTaskService.findAll(technicianId, status, username));
    }

    @GetMapping("/my")
    public ResponseEntity<List<MaintenanceTaskResponse>> getMyTasks(
            Authentication authentication,
            @RequestParam(required = false) String status) {
        String username = authentication == null ? null : authentication.getName();
        return ResponseEntity.ok(maintenanceTaskService.findAll(null, status, username));
    }

    @PostMapping
    @PreAuthorize("hasAnyRole('ADMIN', 'MANAGER')")
    public ResponseEntity<MaintenanceTaskResponse> create(
            @Valid @RequestBody MaintenanceTaskRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(maintenanceTaskService.create(request));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN', 'MANAGER')")
    public ResponseEntity<MaintenanceTaskResponse> update(
            @PathVariable Integer id,
            @Valid @RequestBody MaintenanceTaskRequest request) {
        return ResponseEntity.ok(maintenanceTaskService.update(id, request));
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN', 'MANAGER')")
    public ResponseEntity<Void> delete(@PathVariable Integer id) {
        maintenanceTaskService.delete(id);
        return ResponseEntity.noContent().build();
    }

    @PatchMapping("/{id}/assign")
    @PreAuthorize("hasAnyRole('ADMIN', 'MANAGER')")
    public ResponseEntity<MaintenanceTaskResponse> assign(
            @PathVariable Integer id,
            @Valid @RequestBody MaintenanceTaskAssignRequest request) {
        return ResponseEntity.ok(maintenanceTaskService.assign(id, request));
    }

    @PatchMapping("/{id}/status")
    public ResponseEntity<MaintenanceTaskResponse> updateStatus(
            @PathVariable Integer id,
            @Valid @RequestBody MaintenanceTaskStatusRequest request,
            Authentication authentication) {
        String username = authentication == null ? null : authentication.getName();
        return ResponseEntity.ok(maintenanceTaskService.updateStatus(id, request, username));
    }

    @PostMapping("/{id}/accept")
    @PreAuthorize("hasAnyRole('ADMIN', 'MANAGER')")
    public ResponseEntity<MaintenanceTaskResponse> accept(
            @PathVariable Integer id,
            Authentication authentication) {
        String username = authentication == null ? null : authentication.getName();
        return ResponseEntity.ok(maintenanceTaskService.accept(id, username));
    }
}
