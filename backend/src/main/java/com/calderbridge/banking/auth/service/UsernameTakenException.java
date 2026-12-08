package com.calderbridge.banking.auth.service;

public class UsernameTakenException extends RuntimeException {

    public UsernameTakenException() {
        super("That username is already taken. Choose another.");
    }
}
