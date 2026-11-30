package com.capitec.transaction.controller;

import com.capitec.transaction.dto.*;
import com.capitec.transaction.service.TransactionService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequestMapping("/api/v1")
@RequiredArgsConstructor
public class TransactionController {

    private final TransactionService transactionService;

    @GetMapping("/accounts/{accountId}/transactions")
    @PreAuthorize("hasRole('CUSTOMER')")
    public ResponseEntity<PagedResponse<TransactionResponse>> getAccountTransactions(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable UUID accountId,
            @ModelAttribute TransactionFilterRequest filter,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size) {
        UUID customerId = UUID.fromString(jwt.getSubject());
        return ResponseEntity.ok(
                transactionService.getAccountTransactions(customerId, accountId, filter, page, size));
    }

    @GetMapping("/transactions")
    @PreAuthorize("hasRole('CUSTOMER')")
    public ResponseEntity<PagedResponse<TransactionResponse>> getCustomerTransactions(
            @AuthenticationPrincipal Jwt jwt,
            @ModelAttribute TransactionFilterRequest filter,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size) {
        UUID customerId = UUID.fromString(jwt.getSubject());
        return ResponseEntity.ok(
                transactionService.getCustomerTransactions(customerId, filter, page, size));
    }

    @GetMapping("/transactions/metadata")
    @PreAuthorize("hasRole('CUSTOMER')")
    public ResponseEntity<TransactionMetadataResponse> getMetadata() {
        return ResponseEntity.ok(transactionService.getMetadata());
    }

    @GetMapping("/transactions/{transactionId}")
    @PreAuthorize("hasAnyRole('CUSTOMER', 'AGENT')")
    public ResponseEntity<TransactionResponse> getTransactionById(
            @AuthenticationPrincipal Jwt jwt,
            Authentication authentication,
            @PathVariable UUID transactionId) {
        UUID callerId = UUID.fromString(jwt.getSubject());
        boolean isAgent = authentication.getAuthorities().stream()
                .anyMatch(a -> "ROLE_AGENT".equals(a.getAuthority()));
        return ResponseEntity.ok(
                transactionService.getTransactionById(transactionId, callerId, isAgent));
    }
}
