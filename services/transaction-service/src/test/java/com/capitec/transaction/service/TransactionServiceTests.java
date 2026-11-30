package com.capitec.transaction.service;

import com.capitec.transaction.dto.EnumOption;
import com.capitec.transaction.dto.PagedResponse;
import com.capitec.transaction.dto.TransactionMetadataResponse;
import com.capitec.transaction.dto.TransactionResponse;
import com.capitec.transaction.exception.ResourceNotFoundException;
import com.capitec.transaction.mapper.TransactionMapper;
import com.capitec.transaction.model.AccountType;
import com.capitec.transaction.model.MerchantCategory;
import com.capitec.transaction.model.TransactionEntity;
import com.capitec.transaction.model.TransactionStatus;
import com.capitec.transaction.repo.AccountRepository;
import com.capitec.transaction.repo.TransactionRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentMatchers;
import org.mockito.ArgumentCaptor;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class TransactionServiceTests {

    private final TransactionRepository transactionRepository = mock(TransactionRepository.class);
    private final AccountRepository accountRepository = mock(AccountRepository.class);

    private TransactionService transactionService;

    @BeforeEach
    void setUp() {
        transactionService = new TransactionService(transactionRepository, accountRepository, new TransactionMapper());
    }

    @Test
    void returnsCustomerTransactionsAndCapsPageSize() {
        UUID customerId = UUID.randomUUID();
        TransactionEntity transaction = transaction(UUID.randomUUID(), customerId);
        Pageable requestedPage = PageRequest.of(
                5,
                100,
                Sort.by(Sort.Direction.DESC, "transactionTimestamp"));
        when(transactionRepository.findAll(
                ArgumentMatchers.<Specification<TransactionEntity>>any(), any(Pageable.class)))
                .thenReturn(new PageImpl<>(List.of(transaction), requestedPage, 1000));

        PagedResponse<TransactionResponse> response =
                transactionService.getCustomerTransactions(customerId, null, 5, 500);

        ArgumentCaptor<Pageable> pageableCaptor = ArgumentCaptor.forClass(Pageable.class);
        verify(transactionRepository).findAll(
                ArgumentMatchers.<Specification<TransactionEntity>>any(), pageableCaptor.capture());
        Pageable pageable = pageableCaptor.getValue();
        assertEquals(5, pageable.getPageNumber());
        assertEquals(100, pageable.getPageSize());
        assertEquals(
                Sort.Direction.DESC,
                pageable.getSort().getOrderFor("transactionTimestamp").getDirection());
        assertEquals(100, response.size());
        assertEquals(transaction.getId(), response.content().get(0).id());
        assertEquals(MerchantCategory.GROCERIES, response.content().get(0).merchantCategory());
        assertEquals(TransactionStatus.POSTED, response.content().get(0).status());
    }

    @Test
    void normalizesNegativePageAndNonPositivePageSize() {
        when(transactionRepository.findAll(
                ArgumentMatchers.<Specification<TransactionEntity>>any(), any(Pageable.class)))
                .thenReturn(new PageImpl<TransactionEntity>(List.of()));

        transactionService.getCustomerTransactions(UUID.randomUUID(), null, -2, 0);

        ArgumentCaptor<Pageable> pageableCaptor = ArgumentCaptor.forClass(Pageable.class);
        verify(transactionRepository).findAll(
                ArgumentMatchers.<Specification<TransactionEntity>>any(), pageableCaptor.capture());
        assertEquals(0, pageableCaptor.getValue().getPageNumber());
        assertEquals(1, pageableCaptor.getValue().getPageSize());
    }

    @Test
    void getsAccountTransactionsAfterVerifyingCustomerOwnership() {
        UUID customerId = UUID.randomUUID();
        UUID accountId = UUID.randomUUID();
        when(accountRepository.existsByIdAndCustomerId(accountId, customerId)).thenReturn(true);
        when(transactionRepository.findAll(
                ArgumentMatchers.<Specification<TransactionEntity>>any(), any(Pageable.class)))
                .thenReturn(new PageImpl<TransactionEntity>(List.of()));

        PagedResponse<TransactionResponse> response =
                transactionService.getAccountTransactions(customerId, accountId, null, 0, 10);

        assertEquals(0, response.totalElements());
        verify(accountRepository).existsByIdAndCustomerId(accountId, customerId);
        verify(transactionRepository).findAll(
                ArgumentMatchers.<Specification<TransactionEntity>>any(), any(Pageable.class));
    }

    @Test
    void rejectsAccountTransactionsWhenAccountIsNotOwnedByCustomer() {
        UUID customerId = UUID.randomUUID();
        UUID accountId = UUID.randomUUID();
        when(accountRepository.existsByIdAndCustomerId(accountId, customerId)).thenReturn(false);

        ResourceNotFoundException exception = assertThrows(
                ResourceNotFoundException.class,
                () -> transactionService.getAccountTransactions(customerId, accountId, null, 0, 10));

        assertEquals("Account not found: " + accountId, exception.getMessage());
        verify(transactionRepository, never()).findAll(
                ArgumentMatchers.<Specification<TransactionEntity>>any(), any(Pageable.class));
    }

    @Test
    void getsCustomerTransactionUsingCustomerScopedLookup() {
        UUID customerId = UUID.randomUUID();
        UUID transactionId = UUID.randomUUID();
        TransactionEntity transaction = transaction(transactionId, customerId);
        when(transactionRepository.findByIdAndCustomerId(transactionId, customerId))
                .thenReturn(Optional.of(transaction));

        TransactionResponse response = transactionService.getTransactionById(transactionId, customerId, false);

        assertEquals(transactionId, response.id());
        assertEquals(customerId, response.customerId());
        verify(transactionRepository).findByIdAndCustomerId(transactionId, customerId);
        verify(transactionRepository, never()).findById(transactionId);
    }

    @Test
    void getsAgentTransactionByIdWithoutCustomerScope() {
        UUID agentId = UUID.randomUUID();
        UUID transactionId = UUID.randomUUID();
        TransactionEntity transaction = transaction(transactionId, UUID.randomUUID());
        when(transactionRepository.findById(transactionId)).thenReturn(Optional.of(transaction));

        TransactionResponse response = transactionService.getTransactionById(transactionId, agentId, true);

        assertEquals(transactionId, response.id());
        verify(transactionRepository).findById(transactionId);
        verify(transactionRepository, never()).findByIdAndCustomerId(transactionId, agentId);
    }

    @Test
    void throwsWhenCustomerScopedTransactionIsMissing() {
        UUID customerId = UUID.randomUUID();
        UUID transactionId = UUID.randomUUID();
        when(transactionRepository.findByIdAndCustomerId(transactionId, customerId)).thenReturn(Optional.empty());

        ResourceNotFoundException exception = assertThrows(
                ResourceNotFoundException.class,
                () -> transactionService.getTransactionById(transactionId, customerId, false));

        assertEquals("Transaction not found: " + transactionId, exception.getMessage());
    }

    @Test
    void returnsMetadataForEverySupportedEnumValue() {
        TransactionMetadataResponse metadata = transactionService.getMetadata();

        assertEquals(
                Arrays.stream(TransactionStatus.values())
                        .map(status -> new EnumOption(status.name(), status.getLabel()))
                        .toList(),
                metadata.statuses());
        assertEquals(
                Arrays.stream(MerchantCategory.values())
                        .map(category -> new EnumOption(category.name(), category.getLabel()))
                        .toList(),
                metadata.categories());
        assertEquals(
                Arrays.stream(AccountType.values())
                        .map(type -> new EnumOption(type.name(), type.getLabel()))
                        .toList(),
                metadata.accountTypes());
    }

    private TransactionEntity transaction(UUID id, UUID customerId) {
        return TransactionEntity.builder()
                .id(id)
                .accountId(UUID.randomUUID())
                .customerId(customerId)
                .referenceNumber("TXN-1234567-123456")
                .merchantName("Test merchant")
                .merchantCategory(MerchantCategory.GROCERIES)
                .amount(new BigDecimal("125.50"))
                .currency("ZAR")
                .status(TransactionStatus.POSTED)
                .transactionTimestamp(Instant.parse("2026-01-01T10:00:00Z"))
                .build();
    }
}
