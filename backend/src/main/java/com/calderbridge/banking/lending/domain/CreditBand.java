package com.calderbridge.banking.lending.domain;

/** The bureau's score (300 to 900) in the bands branches are shown instead of the number. */
public enum CreditBand {

    POOR(300, 579),
    FAIR(580, 669),
    GOOD(670, 739),
    VERY_GOOD(740, 799),
    EXCELLENT(800, 900);

    private final int min;
    private final int max;

    CreditBand(int min, int max) {
        this.min = min;
        this.max = max;
    }

    public static CreditBand of(int score) {
        for (CreditBand band : values()) {
            if (score >= band.min && score <= band.max) {
                return band;
            }
        }
        throw new IllegalArgumentException("A credit score is between 300 and 900, not " + score);
    }
}
