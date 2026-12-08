package com.calderbridge.banking.onboarding.domain;

/** Where a customer sits with the bank, as far as the branch network is concerned. */
public enum CustomerStatus {

    /** Application accepted, identity checks not finished. */
    ONBOARDING,

    /** Fully onboarded and using the account. */
    ACTIVE,

    /** No movement for twelve months. */
    DORMANT,

    /** Account closed. */
    CLOSED
}
