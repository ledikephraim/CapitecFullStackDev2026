package com.capitec.dispute.model;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

@Getter
@RequiredArgsConstructor
public enum DisputeReasonCode {
    UNAUTHORIZED_TRANSACTION("Unauthorized / Fraudulent Transaction"),
    DUPLICATE_CHARGE("Duplicate Charge"),
    GOODS_NOT_RECEIVED("Goods or Services Not Received"),
    INCORRECT_AMOUNT("Incorrect Amount Billed"),
    CANCELLED_RECURRING("Cancelled Recurring Payment / Subscription");

    private final String label;
}
