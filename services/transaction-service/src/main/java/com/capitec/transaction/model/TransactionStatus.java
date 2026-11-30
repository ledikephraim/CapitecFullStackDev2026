package com.capitec.transaction.model;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

@Getter
@RequiredArgsConstructor
public enum TransactionStatus {
    POSTED("Posted"),
    PENDING("Pending"),
    REVERSED("Reversed");

    private final String label;
}
