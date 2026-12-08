package com.calderbridge.banking.lending.service;

import com.calderbridge.banking.lending.domain.ApplicationStage;
import com.calderbridge.banking.lending.domain.Product;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

/**
 * How much is in flight, as at {@code asAt}: every open application (SUBMITTED, SCREENING, UNDERWRITING, APPROVED),
 * by stage and by product. {@code value} is the agreed amount where underwriting has set one and the requested amount
 * otherwise; {@code requested} is what was asked for.
 */
public record InFlightSummary(Instant asAt, List<Line> byStage, List<Line> byProduct, Line total) {

    /** One of {@code stage} and {@code product} is set, or neither for the total. */
    public record Line(ApplicationStage stage, Product product, long count, BigDecimal value, BigDecimal requested) {
    }
}
