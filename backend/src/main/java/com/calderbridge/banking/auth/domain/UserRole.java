package com.calderbridge.banking.auth.domain;

/** What a user may do. A user has exactly one. */
public enum UserRole {

    /**
     * The Lending team at head office. Sees every customer and every application, runs credit checks, moves
     * applications through underwriting, approves (up to their own limit) and reads the in-flight figures.
     */
    LENDING,

    /**
     * Someone working at one branch. Sees only the customers registered at their branch and the applications
     * those customers have made, takes new applications and can withdraw one on the customer's instruction. Sees
     * a credit band, never a score, and never which of the Lending team did what.
     */
    BRANCH,

    /**
     * A customer of the bank. Self-registered. Sees only the applications made by the customer record whose
     * email is their account's email, in the customer view.
     */
    CUSTOMER
}
