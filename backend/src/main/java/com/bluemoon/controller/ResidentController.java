package com.bluemoon.controller;

import com.bluemoon.dto.change.ResidenceChangeResponse;
import com.bluemoon.dto.resident.ResidentResponse;
import com.bluemoon.dto.resident.ResidentRequest;
import com.bluemoon.service.ResidenceChangeService;
import com.bluemoon.service.ResidentService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import com.bluemoon.exception.ResourceNotFoundException;
import com.bluemoon.repository.UserRepository;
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
@RequestMapping("/api/residents")
public class ResidentController {

    private final ResidentService residentService;
    private final ResidenceChangeService residenceChangeService;
    private final UserRepository userRepository;

    @GetMapping("/me")
    public ResponseEntity<ResidentResponse> getMyResident(Authentication authentication) {
        var user = userRepository.findByUsername(authentication.getName())
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy tài khoản"));
        if (user.getResidentId() == null) {
            throw new ResourceNotFoundException("Tài khoản cư dân chưa được liên kết với nhân khẩu");
        }
        return ResponseEntity.ok(residentService.findById(user.getResidentId()));
    }

    @GetMapping
    public ResponseEntity<List<ResidentResponse>> getAll(
            @RequestParam(required = false) Integer householdId,
            @RequestParam(required = false) String q,
            @RequestParam(required = false) String status
    ) {
        return ResponseEntity.ok(residentService.findAll(householdId, q, status));
    }

    @GetMapping("/{id}")
    public ResponseEntity<ResidentResponse> get(@PathVariable Integer id) {
        return ResponseEntity.ok(residentService.findById(id));
    }

    @GetMapping("/{id}/changes")
    public ResponseEntity<List<ResidenceChangeResponse>> getChanges(@PathVariable Integer id) {
        residentService.findById(id);
        return ResponseEntity.ok(residenceChangeService.findByResidentId(id));
    }

    @PostMapping
    public ResponseEntity<ResidentResponse> create(@Valid @RequestBody ResidentRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(residentService.create(request));
    }

    @PutMapping("/{id}")
    public ResponseEntity<ResidentResponse> update(@PathVariable Integer id,
                                                   @Valid @RequestBody ResidentRequest request) {
        return ResponseEntity.ok(residentService.update(id, request));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable Integer id) {
        residentService.delete(id);
        return ResponseEntity.noContent().build();
    }
}
