package com.calderbridge.banking.onboarding.service;

/** Something only the Lending team may do. Reported as 403 LENDING_ONLY. */
public class LendingOnlyException extends RuntimeException {

    public LendingOnlyException(String message) {
        super(message);
    }
}
