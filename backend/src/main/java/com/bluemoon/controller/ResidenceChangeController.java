package com.bluemoon.controller;

import com.bluemoon.dto.change.ResidenceChangeResponse;
import com.bluemoon.dto.change.ResidenceChangeRequest;
import com.bluemoon.service.ResidenceChangeService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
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
@RequestMapping("/api/residence-changes")
public class ResidenceChangeController {

    private final ResidenceChangeService residenceChangeService;

    @GetMapping
    public ResponseEntity<List<ResidenceChangeResponse>> getAll(
            @RequestParam(required = false) Integer householdId,
            @RequestParam(required = false) String changeType,
            @RequestParam(required = false) String q
    ) {
        return ResponseEntity.ok(residenceChangeService.findAll(householdId, changeType, q));
    }

    @GetMapping("/{id}")
    public ResponseEntity<ResidenceChangeResponse> get(@PathVariable Integer id) {
        return ResponseEntity.ok(residenceChangeService.findById(id));
    }

    @PostMapping
    public ResponseEntity<ResidenceChangeResponse> create(@Valid @RequestBody ResidenceChangeRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(residenceChangeService.create(request));
    }

    @PutMapping("/{id}")
    public ResponseEntity<ResidenceChangeResponse> update(@PathVariable Integer id,
                                                          @Valid @RequestBody ResidenceChangeRequest request) {
        return ResponseEntity.ok(residenceChangeService.update(id, request));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable Integer id) {
        residenceChangeService.delete(id);
        return ResponseEntity.noContent().build();
    }
}

