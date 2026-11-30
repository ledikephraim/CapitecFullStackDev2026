package com.capitec.transaction.service;

import com.capitec.transaction.dto.*;
import com.capitec.transaction.exception.ResourceNotFoundException;
import com.capitec.transaction.mapper.TransactionMapper;
import com.capitec.transaction.model.AccountType;
import com.capitec.transaction.model.MerchantCategory;
import com.capitec.transaction.model.TransactionEntity;
import com.capitec.transaction.model.TransactionStatus;
import com.capitec.transaction.repo.AccountRepository;
import com.capitec.transaction.repo.TransactionRepository;
import com.capitec.transaction.repo.TransactionSpecifications;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Arrays;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class TransactionService {

    private static final int MAX_PAGE_SIZE = 100;

    private final TransactionRepository transactionRepository;
    private final AccountRepository accountRepository;
    private final TransactionMapper transactionMapper;

    @Transactional(readOnly = true)
    public PagedResponse<TransactionResponse> getCustomerTransactions(
            UUID customerId,
            TransactionFilterRequest filter,
            int page,
            int size) {
        Pageable pageable = buildPageable(page, size);
        Page<TransactionResponse> result = transactionRepository
                .findAll(TransactionSpecifications.forCustomer(customerId, filter), pageable)
                .map(transactionMapper::toResponse);
        return PagedResponse.from(result);
    }

    @Transactional(readOnly = true)
    public PagedResponse<TransactionResponse> getAccountTransactions(
            UUID customerId,
            UUID accountId,
            TransactionFilterRequest filter,
            int page,
            int size) {
        if (!accountRepository.existsByIdAndCustomerId(accountId, customerId)) {
            throw new ResourceNotFoundException("Account not found: " + accountId);
        }

        TransactionFilterRequest scopedFilter = new TransactionFilterRequest(
                accountId,
                filter != null ? filter.search() : null,
                filter != null ? filter.category() : null,
                filter != null ? filter.status() : null,
                filter != null ? filter.fromDate() : null,
                filter != null ? filter.toDate() : null
        );

        return getCustomerTransactions(customerId, scopedFilter, page, size);
    }

    @Transactional(readOnly = true)
    public TransactionResponse getTransactionById(UUID transactionId, UUID callerId, boolean isAgent) {
        TransactionEntity transaction = isAgent
                ? transactionRepository.findById(transactionId)
                        .orElseThrow(() -> new ResourceNotFoundException("Transaction not found: " + transactionId))
                : transactionRepository.findByIdAndCustomerId(transactionId, callerId)
                        .orElseThrow(() -> new ResourceNotFoundException("Transaction not found: " + transactionId));

        return transactionMapper.toResponse(transaction);
    }

    public TransactionMetadataResponse getMetadata() {
        return new TransactionMetadataResponse(
                Arrays.stream(TransactionStatus.values())
                        .map(s -> new EnumOption(s.name(), s.getLabel()))
                        .toList(),
                Arrays.stream(MerchantCategory.values())
                        .map(c -> new EnumOption(c.name(), c.getLabel()))
                        .toList(),
                Arrays.stream(AccountType.values())
                        .map(a -> new EnumOption(a.name(), a.getLabel()))
                        .toList()
        );
    }

    private Pageable buildPageable(int page, int size) {
        int safePage = Math.max(0, page);
        int safeSize = Math.min(Math.max(1, size), MAX_PAGE_SIZE);
        return PageRequest.of(safePage, safeSize, Sort.by(Sort.Direction.DESC, "transactionTimestamp"));
    }
}
