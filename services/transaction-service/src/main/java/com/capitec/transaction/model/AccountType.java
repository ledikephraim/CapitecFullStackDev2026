package com.capitec.transaction.model;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

@Getter
@RequiredArgsConstructor
public enum AccountType {
    GLOBAL_ONE_SAVINGS("Global One Savings"),
    CREDIT_CARD("Credit Card"),
    MONEY_MARKET("Money Market");

    private final String label;
}
