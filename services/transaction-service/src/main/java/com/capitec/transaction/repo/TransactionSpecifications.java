package com.capitec.transaction.repo;

import com.capitec.transaction.dto.TransactionFilterRequest;
import com.capitec.transaction.model.TransactionEntity;
import jakarta.persistence.criteria.Predicate;
import org.springframework.data.jpa.domain.Specification;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.UUID;

public final class TransactionSpecifications {

    private TransactionSpecifications() {
    }

    public static Specification<TransactionEntity> forCustomer(UUID customerId, TransactionFilterRequest filter) {
        return (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();

            // Mandatory tenant/customer isolation
            predicates.add(cb.equal(root.get("customerId"), customerId));

            if (filter == null) {
                return cb.and(predicates.toArray(new Predicate[0]));
            }

            if (filter.accountId() != null) {
                predicates.add(cb.equal(root.get("accountId"), filter.accountId()));
            }

            if (filter.search() != null && !filter.search().isBlank()) {
                String pattern = "%" + filter.search().trim().toLowerCase(Locale.ROOT) + "%";
                Predicate merchantMatch = cb.like(cb.lower(root.get("merchantName")), pattern);
                Predicate referenceMatch = cb.like(cb.lower(root.get("referenceNumber")), pattern);
                predicates.add(cb.or(merchantMatch, referenceMatch));
            }

            if (filter.category() != null) {
                predicates.add(cb.equal(root.get("merchantCategory"), filter.category()));
            }

            if (filter.status() != null) {
                predicates.add(cb.equal(root.get("status"), filter.status()));
            }

            if (filter.fromDate() != null) {
                predicates.add(cb.greaterThanOrEqualTo(root.get("transactionTimestamp"), filter.fromDate()));
            }

            if (filter.toDate() != null) {
                predicates.add(cb.lessThanOrEqualTo(root.get("transactionTimestamp"), filter.toDate()));
            }

            return cb.and(predicates.toArray(new Predicate[0]));
        };
    }
}
