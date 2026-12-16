package com.bluemoon.controller;

import com.bluemoon.dto.payment.PaymentResponse;
import com.bluemoon.dto.payment.PaymentTransactionRequest;
import com.bluemoon.dto.payment.PaymentTransactionResponse;
import com.bluemoon.dto.PageResponse;
import com.bluemoon.service.PaymentService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/payments")
public class PaymentController {

    private final PaymentService paymentService;

    @GetMapping
    public ResponseEntity<PageResponse<PaymentResponse>> getAll(
            @RequestParam(required = false) Integer feeId,
            @RequestParam(required = false) Integer householdId,
            @RequestParam(required = false) String status,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            Authentication authentication) {
        return ResponseEntity.ok(paymentService.findAll(feeId, householdId, status,
                authentication.getName(), page, size));
    }

    @GetMapping("/{id}")
    public ResponseEntity<PaymentResponse> get(@PathVariable Integer id, Authentication authentication) {
        return ResponseEntity.ok(paymentService.findById(id, authentication.getName()));
    }

    @GetMapping("/{id}/transactions")
    public ResponseEntity<List<PaymentTransactionResponse>> transactions(@PathVariable Integer id,
                                                                         Authentication authentication) {
        return ResponseEntity.ok(paymentService.findTransactions(id, authentication.getName()));
    }

    @PostMapping("/{id}/transactions")
    public ResponseEntity<PaymentTransactionResponse> createTransaction(
            @PathVariable Integer id,
            @Valid @RequestBody PaymentTransactionRequest request,
            Authentication authentication) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(paymentService.createTransaction(id, request, authentication.getName()));
    }
}
