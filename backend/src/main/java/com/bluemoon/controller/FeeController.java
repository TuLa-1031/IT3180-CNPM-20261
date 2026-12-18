package com.bluemoon.controller;

import com.bluemoon.dto.fee.FeeDebtResponse;
import com.bluemoon.dto.fee.FeeRequest;
import com.bluemoon.dto.fee.FeeResponse;
import com.bluemoon.dto.payment.PaymentResponse;
import com.bluemoon.dto.PageResponse;
import com.bluemoon.service.FeeService;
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
@RequestMapping("/api/fees")
public class FeeController {

    private final FeeService feeService;

    @GetMapping
    public ResponseEntity<PageResponse<FeeResponse>> getAll(
            @RequestParam(required = false) String status,
            @RequestParam(required = false) Integer year,
            @RequestParam(required = false) Integer month,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return ResponseEntity.ok(feeService.findAll(status, year, month, page, size));
    }

    @GetMapping("/{id}")
    public ResponseEntity<FeeResponse> get(@PathVariable Integer id) {
        return ResponseEntity.ok(feeService.findById(id));
    }

    @PostMapping
    public ResponseEntity<FeeResponse> create(@Valid @RequestBody FeeRequest request,
                                              Authentication authentication) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(feeService.create(request, authentication.getName()));
    }

    @PutMapping("/{id}")
    public ResponseEntity<FeeResponse> update(@PathVariable Integer id,
                                              @Valid @RequestBody FeeRequest request) {
        return ResponseEntity.ok(feeService.update(id, request));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable Integer id) {
        feeService.delete(id);
        return ResponseEntity.noContent().build();
    }

    /** Sinh hóa đơn cho tất cả hộ đang ở (bỏ hộ đã có hóa đơn). */
    @PostMapping("/{id}/generate")
    public ResponseEntity<List<PaymentResponse>> generate(@PathVariable Integer id,
                                                          Authentication authentication) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(feeService.generate(id, authentication.getName()));
    }

    @PostMapping("/{id}/close")
    public ResponseEntity<FeeResponse> close(@PathVariable Integer id) {
        return ResponseEntity.ok(feeService.close(id));
    }

    @GetMapping("/{id}/debts")
    public ResponseEntity<List<FeeDebtResponse>> debts(@PathVariable Integer id) {
        return ResponseEntity.ok(feeService.findDebts(id));
    }
}
