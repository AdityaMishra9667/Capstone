package com.calderbridge.banking.auth.service;

public class EmailTakenException extends RuntimeException {

    public EmailTakenException() {
        super("An account with that email already exists. Log in instead.");
    }
}
