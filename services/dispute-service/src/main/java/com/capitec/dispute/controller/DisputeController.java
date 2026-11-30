
package com.capitec.dispute.controller;

import com.capitec.dispute.dto.*;
import com.capitec.dispute.service.DisputeService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

import java.net.URI;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/disputes")
@RequiredArgsConstructor
public class DisputeController {

    private final DisputeService disputeService;

    @PostMapping
    @PreAuthorize("hasRole('CUSTOMER')")
    public ResponseEntity<DisputeResponse> createDispute(
            @AuthenticationPrincipal Jwt jwt,
            @RequestHeader(value = "Idempotency-Key", required = false) String idempotencyKey,
            @Valid @RequestBody CreateDisputeRequest request) {
        UUID customerId = UUID.fromString(jwt.getSubject());
        String username = resolveUsername(jwt);

        DisputeResponse created = disputeService.createDispute(
                customerId,
                username,
                jwt.getTokenValue(),
                idempotencyKey,
                request
        );

        URI location = URI.create("/api/v1/disputes/" + created.id());
        return ResponseEntity.created(location).body(created);
    }

    @GetMapping
    @PreAuthorize("hasRole('CUSTOMER')")
    public ResponseEntity<PagedResponse<DisputeResponse>> getCustomerDisputes(
            @AuthenticationPrincipal Jwt jwt,
            @ModelAttribute DisputeFilterRequest filter,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size) {
        UUID customerId = UUID.fromString(jwt.getSubject());
        return ResponseEntity.ok(
                disputeService.getCustomerDisputes(customerId, filter, page, size));
    }

    @GetMapping("/queue")
    @PreAuthorize("hasRole('AGENT')")
    public ResponseEntity<PagedResponse<DisputeResponse>> getAgentQueue(
            @AuthenticationPrincipal Jwt jwt,
            @ModelAttribute DisputeFilterRequest filter,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size) {
        UUID agentId = UUID.fromString(jwt.getSubject());
        return ResponseEntity.ok(
                disputeService.getAgentQueue(agentId, filter, page, size));
    }

    @GetMapping("/{disputeId}")
    @PreAuthorize("hasAnyRole('CUSTOMER', 'AGENT')")
    public ResponseEntity<DisputeDetailResponse> getDisputeDetail(
            @AuthenticationPrincipal Jwt jwt,
            Authentication authentication,
            @PathVariable UUID disputeId) {
        UUID callerId = UUID.fromString(jwt.getSubject());
        boolean isAgent = authentication.getAuthorities().stream()
                .anyMatch(a -> "ROLE_AGENT".equals(a.getAuthority()));
        return ResponseEntity.ok(
                disputeService.getDisputeDetail(disputeId, callerId, isAgent));
    }

    @PostMapping("/{disputeId}/claim")
    @PreAuthorize("hasRole('AGENT')")
    public ResponseEntity<DisputeDetailResponse> claimDispute(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable UUID disputeId) {
        UUID agentId = UUID.fromString(jwt.getSubject());
        String agentUsername = resolveUsername(jwt);
        return ResponseEntity.ok(
                disputeService.claimDispute(disputeId, agentId, agentUsername));
    }

    @PostMapping("/{disputeId}/unclaim")
    @PreAuthorize("hasRole('AGENT')")
    public ResponseEntity<DisputeDetailResponse> unclaimDispute(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable UUID disputeId) {
        UUID agentId = UUID.fromString(jwt.getSubject());
        String agentUsername = resolveUsername(jwt);
        return ResponseEntity.ok(
                disputeService.unclaimDispute(disputeId, agentId, agentUsername));
    }

    @PatchMapping("/{disputeId}/status")
    @PreAuthorize("hasRole('AGENT')")
    public ResponseEntity<DisputeDetailResponse> updateDisputeStatus(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable UUID disputeId,
            @Valid @RequestBody UpdateDisputeStatusRequest request) {
        UUID agentId = UUID.fromString(jwt.getSubject());
        String agentUsername = resolveUsername(jwt);
        return ResponseEntity.ok(
                disputeService.updateDisputeStatus(disputeId, agentId, agentUsername, request));
    }

    @GetMapping("/metadata")
    @PreAuthorize("hasAnyRole('CUSTOMER', 'AGENT')")
    public ResponseEntity<DisputeMetadataResponse> getMetadata() {
        return ResponseEntity.ok(disputeService.getMetadata());
    }

    private String resolveUsername(Jwt jwt) {
        String username = jwt.getClaimAsString("username");
        return (username != null && !username.isBlank()) ? username : jwt.getSubject();
    }
}
