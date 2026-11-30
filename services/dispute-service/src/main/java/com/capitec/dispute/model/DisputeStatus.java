package com.capitec.dispute.model;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

import java.util.Set;

@Getter
@RequiredArgsConstructor
public enum DisputeStatus {
    SUBMITTED("Submitted"),
    UNDER_REVIEW("Under Review"),
    APPROVED("Approved"),
    REJECTED("Rejected");

    private final String label;

    public Set<DisputeStatus> allowedNextStates() {
        return switch (this) {
            case SUBMITTED -> Set.of(UNDER_REVIEW);
            case UNDER_REVIEW -> Set.of(SUBMITTED, APPROVED, REJECTED); // SUBMITTED allowed on agent unclaim
            case APPROVED, REJECTED -> Set.of(); // Terminal states
        };
    }

    public boolean canTransitionTo(DisputeStatus target) {
        return target != null && allowedNextStates().contains(target);
    }

    public boolean isTerminal() {
        return this == APPROVED || this == REJECTED;
    }
}
