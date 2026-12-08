package com.calderbridge.banking.onboarding.service;

/** A branch user asked for a customer, or an application, from another branch. Reported as 403 NOT_YOUR_BRANCH. */
public class NotYourBranchException extends RuntimeException {

    public NotYourBranchException(String message) {
        super(message);
    }
}
