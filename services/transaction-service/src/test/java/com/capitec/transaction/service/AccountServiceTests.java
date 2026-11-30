package com.capitec.transaction.service;

import com.capitec.transaction.dto.AccountResponse;
import com.capitec.transaction.dto.CreateAccountRequest;
import com.capitec.transaction.exception.ResourceNotFoundException;
import com.capitec.transaction.mapper.AccountMapper;
import com.capitec.transaction.model.AccountEntity;
import com.capitec.transaction.model.AccountType;
import com.capitec.transaction.repo.AccountRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class AccountServiceTests {

    private final AccountRepository accountRepository = mock(AccountRepository.class);
    private final TransactionSeeder transactionSeeder = mock(TransactionSeeder.class);

    private AccountService accountService;

    @BeforeEach
    void setUp() {
        accountService = new AccountService(accountRepository, transactionSeeder, new AccountMapper());
        when(accountRepository.save(any(AccountEntity.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));
    }

    @Test
    void createsAccountWithDefaultDepositAndSeedsTransactions() {
        UUID customerId = UUID.randomUUID();

        AccountResponse response = accountService.createAccount(
                customerId,
                new CreateAccountRequest(AccountType.GLOBAL_ONE_SAVINGS, null));

        ArgumentCaptor<AccountEntity> accountCaptor = ArgumentCaptor.forClass(AccountEntity.class);
        verify(accountRepository).save(accountCaptor.capture());
        AccountEntity savedAccount = accountCaptor.getValue();

        assertEquals(customerId, savedAccount.getCustomerId());
        assertEquals(AccountType.GLOBAL_ONE_SAVINGS, savedAccount.getAccountType());
        assertEquals("ZAR", savedAccount.getCurrency());
        assertEquals(new BigDecimal("25000.00"), savedAccount.getCurrentBalance());
        assertNotNull(savedAccount.getId());
        assertTrue(savedAccount.getAccountNumber().matches("40\\d{8}"));
        assertEquals(savedAccount.getId(), response.id());
        assertEquals(savedAccount.getAccountNumber(), response.accountNumber());
        assertEquals("Global One Savings", response.accountTypeLabel());
        assertEquals(savedAccount.getCurrentBalance(), response.currentBalance());
        verify(transactionSeeder).seedInitialTransactions(savedAccount);
    }

    @Test
    void createsAccountUsingRequestedInitialDeposit() {
        BigDecimal initialDeposit = new BigDecimal("1250.75");

        AccountResponse response = accountService.createAccount(
                UUID.randomUUID(),
                new CreateAccountRequest(AccountType.CREDIT_CARD, initialDeposit));

        assertEquals(initialDeposit, response.currentBalance());
        assertEquals(AccountType.CREDIT_CARD, response.accountType());
    }

    @Test
    void retriesAccountNumberWhenCandidateAlreadyExists() {
        when(accountRepository.existsByAccountNumber(anyString())).thenReturn(true, false);

        accountService.createAccount(
                UUID.randomUUID(),
                new CreateAccountRequest(AccountType.MONEY_MARKET, BigDecimal.ZERO));

        ArgumentCaptor<String> numberCaptor = ArgumentCaptor.forClass(String.class);
        verify(accountRepository, times(2)).existsByAccountNumber(numberCaptor.capture());
        List<String> candidates = numberCaptor.getAllValues();
        assertNotEquals(candidates.get(0), candidates.get(1));
        assertTrue(candidates.get(0).matches("40\\d{8}"));
        assertTrue(candidates.get(1).matches("40\\d{8}"));
    }

    @Test
    void returnsCustomerAccountsInRepositoryOrder() {
        UUID customerId = UUID.randomUUID();
        AccountEntity first = account(UUID.randomUUID(), customerId, AccountType.GLOBAL_ONE_SAVINGS, "4012345678");
        AccountEntity second = account(UUID.randomUUID(), customerId, AccountType.MONEY_MARKET, "4087654321");
        when(accountRepository.findAllByCustomerIdOrderByCreatedAtAsc(customerId))
                .thenReturn(List.of(first, second));

        List<AccountResponse> responses = accountService.getCustomerAccounts(customerId);

        assertEquals(List.of(first.getId(), second.getId()),
                responses.stream().map(AccountResponse::id).toList());
        assertEquals("Global One Savings", responses.get(0).accountTypeLabel());
        assertEquals("Money Market", responses.get(1).accountTypeLabel());
        verify(accountRepository).findAllByCustomerIdOrderByCreatedAtAsc(customerId);
    }

    @Test
    void returnsAccountOwnedByCustomer() {
        UUID customerId = UUID.randomUUID();
        UUID accountId = UUID.randomUUID();
        AccountEntity account = account(accountId, customerId, AccountType.CREDIT_CARD, "4012345678");
        when(accountRepository.findByIdAndCustomerId(accountId, customerId)).thenReturn(Optional.of(account));

        AccountResponse response = accountService.getCustomerAccount(customerId, accountId);

        assertEquals(accountId, response.id());
        assertEquals(AccountType.CREDIT_CARD, response.accountType());
        verify(accountRepository).findByIdAndCustomerId(accountId, customerId);
    }

    @Test
    void throwsWhenAccountDoesNotBelongToCustomerOrDoesNotExist() {
        UUID customerId = UUID.randomUUID();
        UUID accountId = UUID.randomUUID();
        when(accountRepository.findByIdAndCustomerId(accountId, customerId)).thenReturn(Optional.empty());

        ResourceNotFoundException exception = assertThrows(
                ResourceNotFoundException.class,
                () -> accountService.getCustomerAccount(customerId, accountId));

        assertEquals("Account not found: " + accountId, exception.getMessage());
    }

    private AccountEntity account(UUID id, UUID customerId, AccountType type, String accountNumber) {
        return AccountEntity.builder()
                .id(id)
                .customerId(customerId)
                .accountNumber(accountNumber)
                .accountType(type)
                .currency("ZAR")
                .currentBalance(new BigDecimal("1000.00"))
                .build();
    }
}
