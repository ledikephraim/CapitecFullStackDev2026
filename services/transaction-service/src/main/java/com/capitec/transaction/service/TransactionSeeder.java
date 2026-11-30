package com.capitec.transaction.service;

import com.capitec.transaction.model.AccountEntity;
import com.capitec.transaction.model.MerchantCategory;
import com.capitec.transaction.model.TransactionEntity;
import com.capitec.transaction.model.TransactionStatus;
import com.capitec.transaction.repo.TransactionRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.security.SecureRandom;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Locale;
import java.util.UUID;

@Component
@RequiredArgsConstructor
public class TransactionSeeder {

    private static final SecureRandom RANDOM = new SecureRandom();
    private final TransactionRepository transactionRepository;

    private record SeedTemplate(
            String merchantName,
            MerchantCategory category,
            String amount,
            TransactionStatus status,
            long daysAgo,
            long hoursAgo
    ) {}

    private static final List<SeedTemplate> TEMPLATES = List.of(
            new SeedTemplate("CHECKERS HYPER SANDTON", MerchantCategory.GROCERIES, "1485.50", TransactionStatus.POSTED, 1, 3),
            new SeedTemplate("ENGEN 1-STOP N1 MIDRAND", MerchantCategory.FUEL, "950.00", TransactionStatus.POSTED, 2, 6),
            new SeedTemplate("TAKEALOT.COM CAPE TOWN", MerchantCategory.E_COMMERCE, "3299.00", TransactionStatus.POSTED, 4, 2),
            new SeedTemplate("WOOLWORTHS FOOD ROSEBANK", MerchantCategory.GROCERIES, "642.80", TransactionStatus.POSTED, 6, 5),
            new SeedTemplate("UBER TRIP JOHANNESBURG", MerchantCategory.TRANSPORT, "185.00", TransactionStatus.PENDING, 0, 1),
            new SeedTemplate("ESKOM PREPAID ELECTRICITY", MerchantCategory.UTILITIES, "1200.00", TransactionStatus.POSTED, 9, 4),
            new SeedTemplate("NANDOS DRIVE THRU FOURWAYS", MerchantCategory.DINING, "318.90", TransactionStatus.POSTED, 12, 7),
            new SeedTemplate("DIS-CHEM PHARMACY MALL OF AFRICA", MerchantCategory.GROCERIES, "524.40", TransactionStatus.REVERSED, 5, 2),
            new SeedTemplate("MAKRO WOODMEAD", MerchantCategory.E_COMMERCE, "4750.00", TransactionStatus.POSTED, 18, 1),
            new SeedTemplate("NETFLIX.COM SOUTH AFRICA", MerchantCategory.E_COMMERCE, "199.00", TransactionStatus.POSTED, 22, 8),
            new SeedTemplate("SHELL SELECT RIVONIA", MerchantCategory.FUEL, "820.00", TransactionStatus.POSTED, 28, 3),
            new SeedTemplate("SUPERBALIST.COM (EXPIRED WINDOW)", MerchantCategory.E_COMMERCE, "1650.00", TransactionStatus.POSTED, 75, 4)
    );

    public void seedInitialTransactions(AccountEntity account) {
        Instant now = Instant.now();

        List<TransactionEntity> transactions = TEMPLATES.stream()
                .map(t -> TransactionEntity.builder()
                        .id(UUID.randomUUID())
                        .accountId(account.getId())
                        .customerId(account.getCustomerId())
                        .referenceNumber(generateReferenceNumber())
                        .merchantName(t.merchantName())
                        .merchantCategory(t.category())
                        .amount(new BigDecimal(t.amount()))
                        .currency("ZAR")
                        .status(t.status())
                        .transactionTimestamp(now.minus(t.daysAgo(), ChronoUnit.DAYS)
                                .minus(t.hoursAgo(), ChronoUnit.HOURS))
                        .build())
                .toList();

        transactionRepository.saveAll(transactions);
    }

    private String generateReferenceNumber() {
        int suffix = 100_000 + RANDOM.nextInt(900_000);
        return String.format(Locale.ROOT, "TXN-%d-%06d", System.currentTimeMillis() % 10_000_000L, suffix);
    }
}
