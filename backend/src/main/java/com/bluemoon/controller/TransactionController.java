package com.bluemoon.controller;

import com.bluemoon.dto.payment.PaymentTransactionResponse;
import com.bluemoon.service.PaymentService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@CrossOrigin
@RequiredArgsConstructor
@RequestMapping("/api/transactions")
public class TransactionController {

    private final PaymentService paymentService;

    @PatchMapping("/{id}/approve")
    public ResponseEntity<PaymentTransactionResponse> approve(@PathVariable Integer id,
                                                              Authentication authentication) {
        return ResponseEntity.ok(paymentService.approve(id, authentication.getName()));
    }

    @PatchMapping("/{id}/reject")
    public ResponseEntity<PaymentTransactionResponse> reject(@PathVariable Integer id,
                                                             Authentication authentication) {
        return ResponseEntity.ok(paymentService.reject(id, authentication.getName()));
    }
}