package com.bluemoon.controller;

import com.bluemoon.dto.household.HouseholdResponse;
import com.bluemoon.dto.household.HouseholdRequest;
import com.bluemoon.service.HouseholdService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import com.bluemoon.exception.ResourceNotFoundException;
import com.bluemoon.repository.ResidentRepository;
import com.bluemoon.repository.UserRepository;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.CrossOrigin;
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
@CrossOrigin
@RequiredArgsConstructor
@RequestMapping("/api/households")
public class HouseholdController {

    private final HouseholdService householdService;
    private final ResidentRepository residentRepository;
    private final UserRepository userRepository;

    @GetMapping("/me")
    public ResponseEntity<HouseholdResponse> getMyHousehold(Authentication authentication) {
        var user = userRepository.findByUsername(authentication.getName())
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy tài khoản"));
        if (user.getResidentId() == null) {
            throw new ResourceNotFoundException("Tài khoản cư dân chưa được liên kết với nhân khẩu");
        }
        var resident = residentRepository.findById(user.getResidentId())
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy nhân khẩu"));
        return ResponseEntity.ok(householdService.findById(resident.getHouseholdId()));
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

