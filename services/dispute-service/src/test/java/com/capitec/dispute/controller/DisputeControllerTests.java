package com.capitec.dispute.controller;

import com.capitec.dispute.dto.CreateDisputeRequest;
import com.capitec.dispute.dto.DisputeDetailResponse;
import com.capitec.dispute.dto.DisputeFilterRequest;
import com.capitec.dispute.dto.DisputeMetadataResponse;
import com.capitec.dispute.dto.DisputeResponse;
import com.capitec.dispute.dto.EnumOption;
import com.capitec.dispute.dto.PagedResponse;
import com.capitec.dispute.dto.UpdateDisputeStatusRequest;
import com.capitec.dispute.model.DisputeReasonCode;
import com.capitec.dispute.model.DisputeStatus;
import com.capitec.dispute.service.DisputeService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.jwt.Jwt;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class DisputeControllerTests {

    private final DisputeService disputeService = mock(DisputeService.class);

    private DisputeController disputeController;

    @BeforeEach
    void setUp() {
        disputeController = new DisputeController(disputeService);
    }

    @Test
    void createsDisputeAndReturnsCreatedLocation() {
        UUID customerId = UUID.randomUUID();
        UUID disputeId = UUID.randomUUID();
        Jwt jwt = jwtFor(customerId, "alice");
        CreateDisputeRequest request = request();
        DisputeResponse created = disputeResponse(disputeId);
        when(disputeService.createDispute(customerId, "alice", "access-token", "request-key", request))
                .thenReturn(created);

        var response = disputeController.createDispute(jwt, "request-key", request);

        assertEquals(HttpStatus.CREATED, response.getStatusCode());
        assertEquals("/api/v1/disputes/" + disputeId, response.getHeaders().getLocation().toString());
        assertSame(created, response.getBody());
        verify(disputeService).createDispute(customerId, "alice", "access-token", "request-key", request);
    }

    @Test
    void returnsCustomerDisputesAndForwardsPagination() {
        UUID customerId = UUID.randomUUID();
        Jwt jwt = jwtFor(customerId, "alice");
        DisputeFilterRequest filter = new DisputeFilterRequest(DisputeStatus.SUBMITTED, null, null, null, null);
        PagedResponse<DisputeResponse> disputes = page();
        when(disputeService.getCustomerDisputes(customerId, filter, 2, 20)).thenReturn(disputes);

        var response = disputeController.getCustomerDisputes(jwt, filter, 2, 20);

        assertEquals(HttpStatus.OK, response.getStatusCode());
        assertSame(disputes, response.getBody());
        verify(disputeService).getCustomerDisputes(customerId, filter, 2, 20);
    }

    @Test
    void returnsAgentQueueAndForwardsAgentId() {
        UUID agentId = UUID.randomUUID();
        Jwt jwt = jwtFor(agentId, "agent.one");
        DisputeFilterRequest filter = new DisputeFilterRequest(null, null, null, true, true);
        PagedResponse<DisputeResponse> queue = page();
        when(disputeService.getAgentQueue(agentId, filter, 1, 15)).thenReturn(queue);

        var response = disputeController.getAgentQueue(jwt, filter, 1, 15);

        assertEquals(HttpStatus.OK, response.getStatusCode());
        assertSame(queue, response.getBody());
        verify(disputeService).getAgentQueue(agentId, filter, 1, 15);
    }

    @Test
    void requestsDisputeDetailWithAgentAccessForAgentRole() {
        UUID agentId = UUID.randomUUID();
        UUID disputeId = UUID.randomUUID();
        Jwt jwt = jwtFor(agentId, "agent.one");
        var authentication = authentication("ROLE_AGENT");
        DisputeDetailResponse detail = detail(disputeId);
        when(disputeService.getDisputeDetail(disputeId, agentId, true)).thenReturn(detail);

        var response = disputeController.getDisputeDetail(jwt, authentication, disputeId);

        assertEquals(HttpStatus.OK, response.getStatusCode());
        assertSame(detail, response.getBody());
        verify(disputeService).getDisputeDetail(disputeId, agentId, true);
    }

    @Test
    void requestsDisputeDetailWithCustomerAccessForCustomerRole() {
        UUID customerId = UUID.randomUUID();
        UUID disputeId = UUID.randomUUID();
        Jwt jwt = jwtFor(customerId, "alice");
        var authentication = authentication("ROLE_CUSTOMER");
        DisputeDetailResponse detail = detail(disputeId);
        when(disputeService.getDisputeDetail(disputeId, customerId, false)).thenReturn(detail);

        var response = disputeController.getDisputeDetail(jwt, authentication, disputeId);

        assertEquals(HttpStatus.OK, response.getStatusCode());
        assertSame(detail, response.getBody());
        verify(disputeService).getDisputeDetail(disputeId, customerId, false);
    }

    @Test
    void claimsDisputeUsingJwtAgentIdentity() {
        UUID agentId = UUID.randomUUID();
        UUID disputeId = UUID.randomUUID();
        Jwt jwt = jwtFor(agentId, "agent.one");
        DisputeDetailResponse detail = detail(disputeId);
        when(disputeService.claimDispute(disputeId, agentId, "agent.one")).thenReturn(detail);

        var response = disputeController.claimDispute(jwt, disputeId);

        assertEquals(HttpStatus.OK, response.getStatusCode());
        assertSame(detail, response.getBody());
        verify(disputeService).claimDispute(disputeId, agentId, "agent.one");
    }

    @Test
    void unclaimsDisputeUsingJwtAgentIdentity() {
        UUID agentId = UUID.randomUUID();
        UUID disputeId = UUID.randomUUID();
        Jwt jwt = jwtFor(agentId, "agent.one");
        DisputeDetailResponse detail = detail(disputeId);
        when(disputeService.unclaimDispute(disputeId, agentId, "agent.one")).thenReturn(detail);

        var response = disputeController.unclaimDispute(jwt, disputeId);

        assertEquals(HttpStatus.OK, response.getStatusCode());
        assertSame(detail, response.getBody());
        verify(disputeService).unclaimDispute(disputeId, agentId, "agent.one");
    }

    @Test
    void updatesDisputeStatusUsingJwtAgentIdentity() {
        UUID agentId = UUID.randomUUID();
        UUID disputeId = UUID.randomUUID();
        Jwt jwt = jwtFor(agentId, "agent.one");
        UpdateDisputeStatusRequest request =
                new UpdateDisputeStatusRequest(DisputeStatus.APPROVED, "Refund processed");
        DisputeDetailResponse detail = detail(disputeId);
        when(disputeService.updateDisputeStatus(disputeId, agentId, "agent.one", request)).thenReturn(detail);

        var response = disputeController.updateDisputeStatus(jwt, disputeId, request);

        assertEquals(HttpStatus.OK, response.getStatusCode());
        assertSame(detail, response.getBody());
        verify(disputeService).updateDisputeStatus(disputeId, agentId, "agent.one", request);
    }

    @Test
    void returnsDisputeMetadata() {
        DisputeMetadataResponse metadata = new DisputeMetadataResponse(
                List.of(new EnumOption("UNAUTHORIZED_TRANSACTION", "Unauthorized transaction")),
                List.of(new EnumOption("SUBMITTED", "Submitted")));
        when(disputeService.getMetadata()).thenReturn(metadata);

        var response = disputeController.getMetadata();

        assertEquals(HttpStatus.OK, response.getStatusCode());
        assertSame(metadata, response.getBody());
        verify(disputeService).getMetadata();
    }

    private Jwt jwtFor(UUID subject, String username) {
        return Jwt.withTokenValue("access-token")
                .header("alg", "none")
                .subject(subject.toString())
                .claim("username", username)
                .build();
    }

    private UsernamePasswordAuthenticationToken authentication(String role) {
        return new UsernamePasswordAuthenticationToken(
                "principal",
                null,
                List.of(new SimpleGrantedAuthority(role)));
    }

    private CreateDisputeRequest request() {
        return new CreateDisputeRequest(
                UUID.randomUUID(),
                DisputeReasonCode.UNAUTHORIZED_TRANSACTION,
                "Unauthorized purchase",
                new BigDecimal("125.50"));
    }

    private PagedResponse<DisputeResponse> page() {
        return new PagedResponse<>(List.of(), 0, 10, 0, 0, true, true);
    }

    private DisputeDetailResponse detail(UUID id) {
        return new DisputeDetailResponse(disputeResponse(id), List.of());
    }

    private DisputeResponse disputeResponse(UUID id) {
        return new DisputeResponse(
                id,
                "DSP-2026-000001",
                UUID.randomUUID(),
                UUID.randomUUID(),
                UUID.randomUUID(),
                "Test merchant",
                "TXN-1234567-123456",
                new BigDecimal("125.50"),
                "ZAR",
                DisputeReasonCode.UNAUTHORIZED_TRANSACTION,
                DisputeReasonCode.UNAUTHORIZED_TRANSACTION.getLabel(),
                "Unauthorized purchase",
                DisputeStatus.SUBMITTED,
                DisputeStatus.SUBMITTED.getLabel(),
                null,
                null,
                null,
                Instant.now(),
                Instant.now());
    }
}
