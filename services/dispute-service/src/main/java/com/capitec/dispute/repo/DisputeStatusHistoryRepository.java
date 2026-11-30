package com.capitec.dispute.repo;

import com.capitec.dispute.model.DisputeStatusHistoryEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface DisputeStatusHistoryRepository extends JpaRepository<DisputeStatusHistoryEntity, UUID> {

    List<DisputeStatusHistoryEntity> findAllByDisputeIdOrderByChangedAtAsc(UUID disputeId);
}
