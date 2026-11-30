package com.capitec.transaction.service;

import com.capitec.transaction.dto.AccountResponse;
import com.capitec.transaction.dto.CreateAccountRequest;
import com.capitec.transaction.exception.ResourceNotFoundException;
import com.capitec.transaction.mapper.AccountMapper;
import com.capitec.transaction.model.AccountEntity;
import com.capitec.transaction.repo.AccountRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.security.SecureRandom;
import java.util.List;
import java.util.Locale;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class AccountService {

    private static final SecureRandom RANDOM = new SecureRandom();

    private final AccountRepository accountRepository;
    private final TransactionSeeder transactionSeeder;
    private final AccountMapper accountMapper;

    @Transactional
    public AccountResponse createAccount(UUID customerId, CreateAccountRequest request) {
        AccountEntity account = AccountEntity.builder()
                .id(UUID.randomUUID())
                .customerId(customerId)
                .accountNumber(generateUniqueAccountNumber())
                .accountType(request.accountType())
                .currency("ZAR")
                .currentBalance(request.resolvedInitialDeposit())
                .build();

        AccountEntity saved = accountRepository.save(account);
        transactionSeeder.seedInitialTransactions(saved);

        log.info("Created {} account {} with seeded transactions",
                saved.getAccountType(), saved.getAccountNumber());

        return accountMapper.toResponse(saved);
    }

    @Transactional(readOnly = true)
    public List<AccountResponse> getCustomerAccounts(UUID customerId) {
        return accountRepository.findAllByCustomerIdOrderByCreatedAtAsc(customerId).stream()
                .map(accountMapper::toResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public AccountResponse getCustomerAccount(UUID customerId, UUID accountId) {
        AccountEntity account = accountRepository.findByIdAndCustomerId(accountId, customerId)
                .orElseThrow(() -> new ResourceNotFoundException("Account not found: " + accountId));
        return accountMapper.toResponse(account);
    }

    private String generateUniqueAccountNumber() {
        String candidate;
        do {
            long eightDigits = 10_000_000L + RANDOM.nextLong(90_000_000L);
            candidate = String.format(Locale.ROOT, "40%08d", eightDigits);
        } while (accountRepository.existsByAccountNumber(candidate));
        return candidate;
    }
}
