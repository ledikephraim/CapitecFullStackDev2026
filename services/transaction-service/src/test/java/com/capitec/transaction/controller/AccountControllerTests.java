package com.capitec.transaction.controller;

import com.capitec.transaction.dto.AccountResponse;
import com.capitec.transaction.dto.CreateAccountRequest;
import com.capitec.transaction.model.AccountType;
import com.capitec.transaction.service.AccountService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.security.oauth2.jwt.Jwt;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class AccountControllerTests {

    private final AccountService accountService = mock(AccountService.class);

    private AccountController accountController;

    @BeforeEach
    void setUp() {
        accountController = new AccountController(accountService);
    }

    @Test
    void createsAccountAndReturnsCreatedLocation() {
        UUID customerId = UUID.randomUUID();
        UUID accountId = UUID.randomUUID();
        Jwt jwt = jwtFor(customerId);
        CreateAccountRequest request = new CreateAccountRequest(AccountType.GLOBAL_ONE_SAVINGS, BigDecimal.ZERO);
        AccountResponse created = accountResponse(accountId, AccountType.GLOBAL_ONE_SAVINGS);
        when(accountService.createAccount(customerId, request)).thenReturn(created);

        var response = accountController.createAccount(jwt, request);

        assertEquals(HttpStatus.CREATED, response.getStatusCode());
        assertEquals("/api/v1/accounts/" + accountId, response.getHeaders().getLocation().toString());
        assertSame(created, response.getBody());
        verify(accountService).createAccount(customerId, request);
    }

    @Test
    void returnsAccountsForJwtCustomer() {
        UUID customerId = UUID.randomUUID();
        Jwt jwt = jwtFor(customerId);
        List<AccountResponse> accounts = List.of(
                accountResponse(UUID.randomUUID(), AccountType.GLOBAL_ONE_SAVINGS),
                accountResponse(UUID.randomUUID(), AccountType.MONEY_MARKET));
        when(accountService.getCustomerAccounts(customerId)).thenReturn(accounts);

        var response = accountController.getAccounts(jwt);

        assertEquals(HttpStatus.OK, response.getStatusCode());
        assertSame(accounts, response.getBody());
        verify(accountService).getCustomerAccounts(customerId);
    }

    @Test
    void returnsRequestedCustomerAccount() {
        UUID customerId = UUID.randomUUID();
        UUID accountId = UUID.randomUUID();
        Jwt jwt = jwtFor(customerId);
        AccountResponse account = accountResponse(accountId, AccountType.CREDIT_CARD);
        when(accountService.getCustomerAccount(customerId, accountId)).thenReturn(account);

        var response = accountController.getAccount(jwt, accountId);

        assertEquals(HttpStatus.OK, response.getStatusCode());
        assertSame(account, response.getBody());
        verify(accountService).getCustomerAccount(customerId, accountId);
    }

    private Jwt jwtFor(UUID customerId) {
        return Jwt.withTokenValue("test-token")
                .header("alg", "none")
                .subject(customerId.toString())
                .build();
    }

    private AccountResponse accountResponse(UUID id, AccountType type) {
        return new AccountResponse(
                id,
                "4012345678",
                type,
                type.getLabel(),
                "ZAR",
                new BigDecimal("1000.00"),
                null);
    }
}
