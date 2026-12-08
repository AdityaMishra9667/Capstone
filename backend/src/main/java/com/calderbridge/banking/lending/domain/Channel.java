package com.calderbridge.banking.lending.domain;

/** How an application reached the bank. */
public enum Channel {

    /** Taken by a branch, for one of their customers. */
    BRANCH,

    /** Keyed in by the Lending team, usually when a customer rang. */
    LENDING,

    /** Made by the customer themselves, signed in. */
    ONLINE
}
