package com.capitec.dispute.repo;

import com.capitec.dispute.model.DisputeEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;

import java.util.Optional;
import java.util.UUID;

public interface DisputeRepository extends
        JpaRepository<DisputeEntity, UUID>,
        JpaSpecificationExecutor<DisputeEntity> {

    boolean existsByTransactionId(UUID transactionId);

    Optional<DisputeEntity> findByCustomerIdAndIdempotencyKey(UUID customerId, String idempotencyKey);

    Optional<DisputeEntity> findByIdAndCustomerId(UUID id, UUID customerId);

    @Query(value = "SELECT nextval('dispute_ref_seq')", nativeQuery = true)
    long nextDisputeReferenceNumber();
}
