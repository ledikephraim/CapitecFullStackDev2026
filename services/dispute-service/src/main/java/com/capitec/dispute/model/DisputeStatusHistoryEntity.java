package com.capitec.dispute.model;

import jakarta.persistence.*;
import lombok.*;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "dispute_status_history")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@AllArgsConstructor
@Builder
public class DisputeStatusHistoryEntity {

    @Id
    private UUID id;

    @Column(name = "dispute_id", nullable = false, updatable = false)
    private UUID disputeId;

    @Enumerated(EnumType.STRING)
    @Column(name = "from_status", length = 30, updatable = false)
    private DisputeStatus fromStatus;

    @Enumerated(EnumType.STRING)
    @Column(name = "to_status", nullable = false, length = 30, updatable = false)
    private DisputeStatus toStatus;

    @Column(name = "changed_by_id", nullable = false, updatable = false)
    private UUID changedById;

    @Column(name = "changed_by_username", nullable = false, length = 100, updatable = false)
    private String changedByUsername;

    @Column(name = "changed_by_role", nullable = false, length = 30, updatable = false)
    private String changedByRole;

    @Column(columnDefinition = "TEXT", updatable = false)
    private String notes;

    @Column(name = "changed_at", nullable = false, updatable = false)
    @Builder.Default
    private Instant changedAt = Instant.now();
}
