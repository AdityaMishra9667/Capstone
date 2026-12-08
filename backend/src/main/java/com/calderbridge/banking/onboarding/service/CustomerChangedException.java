package com.calderbridge.banking.onboarding.service;

/** Someone else saved the customer after the caller opened it. Reported as 409 CUSTOMER_CHANGED. */
public class CustomerChangedException extends RuntimeException {

    public CustomerChangedException(String message) {
        super(message);
    }
}
