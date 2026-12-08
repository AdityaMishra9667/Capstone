package com.calderbridge.banking.onboarding.web;

import com.calderbridge.banking.onboarding.service.InvalidParameterException;

import java.util.Arrays;
import java.util.Locale;

/** Reading optional query parameters. An unknown value is a 400 INVALID_PARAMETER, never a 500. */
public final class Params {

    private Params() {
    }

    /** Null for a missing or blank value. */
    public static <E extends Enum<E>> E optionalEnum(Class<E> type, String value, String name) {
        if (value == null || value.isBlank()) {
            return null;
        }
        try {
            return Enum.valueOf(type, value.trim().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException ex) {
            throw new InvalidParameterException(name + " must be one of " + Arrays.toString(type.getEnumConstants()));
        }
    }

    public static <E extends Enum<E>> E requiredEnum(Class<E> type, String value, String name) {
        E parsed = optionalEnum(type, value, name);
        if (parsed == null) {
            throw new InvalidParameterException(name + " is required");
        }
        return parsed;
    }

    /** Null for a missing or blank value; trimmed otherwise. */
    public static String optionalText(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }
}
