package com.calderbridge.banking.config;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.Locale;

/**
 * Calderbridge is a UK bank: every branch is in England, Wales or Scotland. Instants are stored and sent in UTC, but
 * a calendar day (the day a loan is paid out, "today") is a day in the UK: {@code Europe/London}, GMT in winter and
 * BST in summer. A date of birth is a calendar day with no time zone at all.
 */
public final class UkTime {

    public static final ZoneId ZONE = ZoneId.of("Europe/London");

    private static final DateTimeFormatter LONG_DATE = DateTimeFormatter.ofPattern("d MMMM yyyy", Locale.UK);
    private static final DateTimeFormatter DATE_TIME = DateTimeFormatter.ofPattern("d MMMM yyyy, HH:mm z", Locale.UK);

    private UkTime() {
    }

    /** Today's date in the UK, by the injected clock. */
    public static LocalDate today(Clock clock) {
        return LocalDate.ofInstant(clock.instant(), ZONE);
    }

    /** "27 July 2026", for messages a person reads. */
    public static String format(LocalDate date) {
        return date.format(LONG_DATE);
    }

    /** "27 July 2026, 14:05 BST", for messages a person reads. */
    public static String formatDateTime(Instant instant) {
        return instant.atZone(ZONE).format(DATE_TIME);
    }
}
