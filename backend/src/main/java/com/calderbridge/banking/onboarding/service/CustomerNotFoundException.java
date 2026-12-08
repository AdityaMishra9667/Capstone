package com.calderbridge.banking.onboarding.service;

public class CustomerNotFoundException extends RuntimeException {

    public CustomerNotFoundException(String customerRef) {
        super("No customer with reference " + customerRef + ".");
    }
}
