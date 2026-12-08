package com.calderbridge.banking.auth.service;

/** Unknown user, wrong password or disabled account. The caller is never told which. */
public class InvalidCredentialsException extends RuntimeException {

    public InvalidCredentialsException() {
        super("Email or password is incorrect.");
    }
}
