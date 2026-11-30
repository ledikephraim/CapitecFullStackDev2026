package com.capitec.transaction.controller;

import com.capitec.transaction.dto.PagedResponse;
import com.capitec.transaction.dto.TransactionFilterRequest;
import com.capitec.transaction.dto.TransactionMetadataResponse;
import com.capitec.transaction.dto.TransactionResponse;
import com.capitec.transaction.service.TransactionService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.jwt.Jwt;

import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class TransactionControllerTests {

    private final TransactionService transactionService = mock(TransactionService.class);

    private TransactionController transactionController;

    @BeforeEach
    void setUp() {
        transactionController = new TransactionController(transactionService);
    }

    @Test
    void returnsTransactionsForRequestedAccountAndPassesPaging() {
        UUID customerId = UUID.randomUUID();
        UUID accountId = UUID.randomUUID();
        Jwt jwt = jwtFor(customerId);
        TransactionFilterRequest filter = new TransactionFilterRequest(null, "market", null, null, null, null);
        PagedResponse<TransactionResponse> transactions = page(2, 25);
        when(transactionService.getAccountTransactions(customerId, accountId, filter, 2, 25))
                .thenReturn(transactions);

        var response = transactionController.getAccountTransactions(jwt, accountId, filter, 2, 25);

        assertEquals(HttpStatus.OK, response.getStatusCode());
        assertSame(transactions, response.getBody());
        verify(transactionService).getAccountTransactions(customerId, accountId, filter, 2, 25);
    }

    @Test
    void returnsCustomerTransactionsAndPassesPaging() {
        UUID customerId = UUID.randomUUID();
        Jwt jwt = jwtFor(customerId);
        TransactionFilterRequest filter = new TransactionFilterRequest(null, null, null, null, null, null);
        PagedResponse<TransactionResponse> transactions = page(1, 10);
        when(transactionService.getCustomerTransactions(customerId, filter, 1, 10)).thenReturn(transactions);

        var response = transactionController.getCustomerTransactions(jwt, filter, 1, 10);

        assertEquals(HttpStatus.OK, response.getStatusCode());
        assertSame(transactions, response.getBody());
        verify(transactionService).getCustomerTransactions(customerId, filter, 1, 10);
    }

    @Test
    void returnsTransactionMetadata() {
        TransactionMetadataResponse metadata = new TransactionMetadataResponse(List.of(), List.of(), List.of());
        when(transactionService.getMetadata()).thenReturn(metadata);

        var response = transactionController.getMetadata();

        assertEquals(HttpStatus.OK, response.getStatusCode());
        assertSame(metadata, response.getBody());
        verify(transactionService).getMetadata();
    }

    @Test
    void requestsTransactionAsCustomerWithoutAgentPrivilege() {
        UUID customerId = UUID.randomUUID();
        UUID transactionId = UUID.randomUUID();
        Jwt jwt = jwtFor(customerId);
        var authentication = new UsernamePasswordAuthenticationToken(
                "customer",
                null,
                List.of(new SimpleGrantedAuthority("ROLE_CUSTOMER")));
        TransactionResponse transaction = transactionResponse(transactionId);
        when(transactionService.getTransactionById(transactionId, customerId, false)).thenReturn(transaction);

        var response = transactionController.getTransactionById(jwt, authentication, transactionId);

        assertEquals(HttpStatus.OK, response.getStatusCode());
        assertSame(transaction, response.getBody());
        verify(transactionService).getTransactionById(transactionId, customerId, false);
    }

    @Test
    void requestsTransactionAsAgentWithAgentPrivilege() {
        UUID agentId = UUID.randomUUID();
        UUID transactionId = UUID.randomUUID();
        Jwt jwt = jwtFor(agentId);
        var authentication = new UsernamePasswordAuthenticationToken(
                "agent",
                null,
                List.of(new SimpleGrantedAuthority("ROLE_AGENT")));
        TransactionResponse transaction = transactionResponse(transactionId);
        when(transactionService.getTransactionById(transactionId, agentId, true)).thenReturn(transaction);

        var response = transactionController.getTransactionById(jwt, authentication, transactionId);

        assertEquals(HttpStatus.OK, response.getStatusCode());
        assertSame(transaction, response.getBody());
        verify(transactionService).getTransactionById(transactionId, agentId, true);
    }

    private Jwt jwtFor(UUID subject) {
        return Jwt.withTokenValue("test-token")
                .header("alg", "none")
                .subject(subject.toString())
                .build();
    }

    private PagedResponse<TransactionResponse> page(int page, int size) {
        return new PagedResponse<>(List.of(), page, size, 0, 0, page == 0, true);
    }

    private TransactionResponse transactionResponse(UUID id) {
        return new TransactionResponse(
                id,
                UUID.randomUUID(),
                UUID.randomUUID(),
                "TXN-1234567-123456",
                "Test merchant",
                null,
                null,
                null,
                "ZAR",
                null,
                null,
                null);
    }
}
