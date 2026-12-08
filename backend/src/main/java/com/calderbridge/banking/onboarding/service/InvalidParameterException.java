package com.calderbridge.banking.onboarding.service;

/** A query parameter that is missing or not one of the allowed values. Reported as 400 INVALID_PARAMETER. */
public class InvalidParameterException extends RuntimeException {

    public InvalidParameterException(String message) {
        super(message);
    }
}
