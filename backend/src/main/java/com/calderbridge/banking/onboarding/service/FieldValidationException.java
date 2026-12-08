package com.calderbridge.banking.onboarding.service;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * A rule about one or more fields that needs the database or the clock, so Bean Validation cannot check it.
 * Reported exactly like a Bean Validation failure: 400 {@code {"error": "VALIDATION_FAILED", "fields": {...}}}.
 */
public class FieldValidationException extends RuntimeException {

    private final Map<String, String> fields;

    public FieldValidationException(String field, String message) {
        super(field + ": " + message);
        this.fields = new LinkedHashMap<>();
        this.fields.put(field, message);
    }

    public Map<String, String> getFields() {
        return fields;
    }
}
