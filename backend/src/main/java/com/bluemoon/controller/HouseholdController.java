package com.bluemoon.controller;

import com.bluemoon.dto.household.HouseholdResponse;
import com.bluemoon.dto.household.HouseholdRequest;
import com.bluemoon.dto.resident.ResidentResponse;
import com.bluemoon.service.HouseholdService;
import com.bluemoon.service.ResidentScope;
import com.bluemoon.service.ResidentService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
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
@RequestMapping("/api/households")
public class HouseholdController {

    private final HouseholdService householdService;
    private final ResidentService residentService;
    private final ResidentScope residentScope;

    @GetMapping("/me")
    public ResponseEntity<HouseholdResponse> getMyHousehold(Authentication authentication) {
        var scope = residentScope.of(authentication.getName());
        return ResponseEntity.ok(householdService.findById(scope.householdId()));
    }

    /** Cư dân xem danh sách nhân khẩu trong hộ mình (G3-K2). */
    @GetMapping("/me/residents")
    public ResponseEntity<List<ResidentResponse>> getMyHouseholdResidents(Authentication authentication) {
        var scope = residentScope.of(authentication.getName());
        return ResponseEntity.ok(residentService.findAll(scope.householdId(), null, null));
    }

    @GetMapping
    public ResponseEntity<List<HouseholdResponse>> getAll(
            @RequestParam(required = false) String q,
            @RequestParam(required = false) String status
    ) {
        return ResponseEntity.ok(householdService.findAll(q, status));
    }

    @GetMapping("/{id}")
    public ResponseEntity<HouseholdResponse> get(@PathVariable Integer id) {
        return ResponseEntity.ok(householdService.findById(id));
    }

    @GetMapping("/{id}/residents")
    public ResponseEntity<List<ResidentResponse>> getHouseholdResidents(@PathVariable Integer id) {
        householdService.findById(id);
        return ResponseEntity.ok(residentService.findAll(id, null, null));
    }

    @PostMapping
    public ResponseEntity<HouseholdResponse> create(@Valid @RequestBody HouseholdRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(householdService.create(request));
    }

    @PutMapping("/{id}")
    public ResponseEntity<HouseholdResponse> update(@PathVariable Integer id,
                                                    @Valid @RequestBody HouseholdRequest request) {
        return ResponseEntity.ok(householdService.update(id, request));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable Integer id) {
        householdService.delete(id);
        return ResponseEntity.noContent().build();
    }
}
