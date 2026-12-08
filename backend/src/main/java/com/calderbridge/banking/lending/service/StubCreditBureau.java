package com.calderbridge.banking.lending.service;

import org.springframework.stereotype.Component;

import java.time.Duration;
import java.util.Locale;
import java.util.concurrent.atomic.AtomicLong;

/**
 * A credit bureau that needs no network and no credentials, and always gives the same person the same score.
 *
 * <p>The score is worked out from the National Insurance number (letters and digits only, upper case):
 * {@code h = (h * 31 + c) mod 1,000,003} over its characters, then {@code 300 + h mod 601}. The numbers listed in
 * {@link BureauProperties} are slow, or unavailable, so the screens can be tried against both.
 */
@Component
public class StubCreditBureau implements CreditBureau {

    private final BureauProperties properties;
    private final AtomicLong searches = new AtomicLong();

    public StubCreditBureau(BureauProperties properties) {
        this.properties = properties;
    }

    @Override
    public BureauReport check(String nationalInsuranceNumber) {
        String ni = normalise(nationalInsuranceNumber);
        if (listed(properties.getUnavailable(), ni)) {
            pause(properties.getUnavailableDelay());
            throw new BureauUnavailableException("The bureau did not answer for this search");
        }
        if (listed(properties.getSlow(), ni)) {
            pause(properties.getSlowDelay());
        }
        return new BureauReport(score(ni), String.format("NGC-%06d-%04d", Math.abs(ni.hashCode()) % 1_000_000,
                searches.incrementAndGet() % 10_000));
    }

    /** The deterministic score for a National Insurance number. */
    public static int score(String nationalInsuranceNumber) {
        long h = 0;
        for (char c : normalise(nationalInsuranceNumber).toCharArray()) {
            h = (h * 31 + c) % 1_000_003;
        }
        return 300 + (int) (h % 601);
    }

    static String normalise(String nationalInsuranceNumber) {
        return nationalInsuranceNumber.replaceAll("[^A-Za-z0-9]", "").toUpperCase(Locale.ROOT);
    }

    private static boolean listed(java.util.List<String> numbers, String ni) {
        return numbers.stream().map(StubCreditBureau::normalise).anyMatch(ni::equals);
    }

    private static void pause(Duration duration) {
        if (duration.isZero() || duration.isNegative()) {
            return;
        }
        try {
            Thread.sleep(duration.toMillis());
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
            throw new BureauUnavailableException("Interrupted while waiting for the bureau");
        }
    }
}
