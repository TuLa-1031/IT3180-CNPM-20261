package com.bluemoon.controller;

import com.bluemoon.dto.utility.UtilityBillRequest;
import com.bluemoon.dto.utility.UtilityBillResponse;
import com.bluemoon.dto.PageResponse;
import com.bluemoon.service.UtilityBillService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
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
@RequestMapping("/api/utility-bills")
public class UtilityBillController {

    private final UtilityBillService utilityBillService;

    @GetMapping
    public ResponseEntity<PageResponse<UtilityBillResponse>> getAll(
            @RequestParam(required = false) Integer householdId,
            @RequestParam(required = false) Integer month,
            @RequestParam(required = false) Integer year,
            @RequestParam(required = false) String status,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            Authentication authentication) {
        return ResponseEntity.ok(utilityBillService.findAll(householdId, month, year, status,
                authentication.getName(), page, size));
    }

    @GetMapping("/{id}")
    public ResponseEntity<UtilityBillResponse> get(@PathVariable Integer id, Authentication authentication) {
        return ResponseEntity.ok(utilityBillService.findById(id, authentication.getName()));
    }

    @PostMapping
    public ResponseEntity<UtilityBillResponse> create(@Valid @RequestBody UtilityBillRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(utilityBillService.create(request));
    }

    @PutMapping("/{id}")
    public ResponseEntity<UtilityBillResponse> update(@PathVariable Integer id,
                                                      @Valid @RequestBody UtilityBillRequest request) {
        return ResponseEntity.ok(utilityBillService.update(id, request));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable Integer id) {
        utilityBillService.delete(id);
        return ResponseEntity.noContent().build();
    }

    @PatchMapping("/{id}/pay")
    public ResponseEntity<UtilityBillResponse> pay(@PathVariable Integer id) {
        return ResponseEntity.ok(utilityBillService.pay(id));
    }
}
