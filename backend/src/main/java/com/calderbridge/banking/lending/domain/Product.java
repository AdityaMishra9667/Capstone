package com.calderbridge.banking.lending.domain;

import java.math.BigDecimal;

/**
 * What Calderbridge lends, and the limits each product is sold within. Amounts are inclusive; terms are whole
 * months, inclusive. These are the bank's limits, not the UI's: the server refuses anything outside them.
 */
public enum Product {

    PERSONAL_LOAN("Personal loan", "1000.00", "25000.00", 12, 84),
    CAR_LOAN("Car loan", "3000.00", "50000.00", 12, 60),
    HOME_IMPROVEMENT("Home improvement loan", "5000.00", "100000.00", 12, 120),
    SMALL_BUSINESS("Small business loan", "10000.00", "250000.00", 12, 120);

    private final String label;
    private final BigDecimal minAmount;
    private final BigDecimal maxAmount;
    private final int minTermMonths;
    private final int maxTermMonths;

    Product(String label, String minAmount, String maxAmount, int minTermMonths, int maxTermMonths) {
        this.label = label;
        this.minAmount = new BigDecimal(minAmount);
        this.maxAmount = new BigDecimal(maxAmount);
        this.minTermMonths = minTermMonths;
        this.maxTermMonths = maxTermMonths;
    }

    public String label() {
        return label;
    }

    public BigDecimal minAmount() {
        return minAmount;
    }

    public BigDecimal maxAmount() {
        return maxAmount;
    }

    public int minTermMonths() {
        return minTermMonths;
    }

    public int maxTermMonths() {
        return maxTermMonths;
    }
}
