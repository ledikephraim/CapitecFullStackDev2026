package com.capitec.dispute.repo;

import com.capitec.dispute.dto.DisputeFilterRequest;
import com.capitec.dispute.model.DisputeEntity;
import jakarta.persistence.criteria.Predicate;
import org.springframework.data.jpa.domain.Specification;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.UUID;

public final class DisputeSpecifications {

    private DisputeSpecifications() {
    }

    public static Specification<DisputeEntity> forCustomer(UUID customerId, DisputeFilterRequest filter) {
        return (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            predicates.add(cb.equal(root.get("customerId"), customerId));

            if (filter == null) {
                return cb.and(predicates.toArray(new Predicate[0]));
            }

            if (filter.status() != null) {
                predicates.add(cb.equal(root.get("status"), filter.status()));
            }

            if (filter.reasonCode() != null) {
                predicates.add(cb.equal(root.get("reasonCode"), filter.reasonCode()));
            }

            addSearchPredicate(predicates, root, cb, filter.search(), false);

            return cb.and(predicates.toArray(new Predicate[0]));
        };
    }

    public static Specification<DisputeEntity> forAgentQueue(UUID agentId, DisputeFilterRequest filter) {
        return (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();

            if (filter == null) {
                return cb.and(predicates.toArray(new Predicate[0]));
            }

            if (Boolean.TRUE.equals(filter.unassigned())) {
                predicates.add(cb.isNull(root.get("assignedAgentId")));
            } else if (Boolean.TRUE.equals(filter.assignedToMe())) {
                predicates.add(cb.equal(root.get("assignedAgentId"), agentId));
            }

            if (filter.status() != null) {
                predicates.add(cb.equal(root.get("status"), filter.status()));
            }

            if (filter.reasonCode() != null) {
                predicates.add(cb.equal(root.get("reasonCode"), filter.reasonCode()));
            }

            addSearchPredicate(predicates, root, cb, filter.search(), true);

            return cb.and(predicates.toArray(new Predicate[0]));
        };
    }

    private static void addSearchPredicate(
            List<Predicate> predicates,
            jakarta.persistence.criteria.Root<DisputeEntity> root,
            jakarta.persistence.criteria.CriteriaBuilder cb,
            String search,
            boolean includeCustomerId) {
        if (search == null || search.isBlank()) {
            return;
        }

        String pattern = "%" + search.trim().toLowerCase(Locale.ROOT) + "%";
        List<Predicate> searchFields = new ArrayList<>();
        searchFields.add(cb.like(cb.lower(root.get("disputeReference")), pattern));
        searchFields.add(cb.like(cb.lower(root.get("merchantName")), pattern));
        searchFields.add(cb.like(cb.lower(root.get("transactionReference")), pattern));

        if (includeCustomerId) {
            searchFields.add(cb.like(cb.lower(root.get("customerId").as(String.class)), pattern));
        }

        predicates.add(cb.or(searchFields.toArray(new Predicate[0])));
    }
}
