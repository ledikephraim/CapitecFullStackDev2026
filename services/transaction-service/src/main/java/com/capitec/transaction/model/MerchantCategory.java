package com.capitec.transaction.model;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

@Getter
@RequiredArgsConstructor
public enum MerchantCategory {
    GROCERIES("Groceries"),
    FUEL("Fuel & Petrol"),
    UTILITIES("Utilities"),
    E_COMMERCE("E-Commerce"),
    DINING("Dining & Takeaway"),
    TRANSPORT("Transport");

    private final String label;
}
