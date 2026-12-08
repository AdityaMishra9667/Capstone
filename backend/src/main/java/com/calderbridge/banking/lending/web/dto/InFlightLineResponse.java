package com.calderbridge.banking.lending.web.dto;

import com.fasterxml.jackson.annotation.JsonInclude;

import java.math.BigDecimal;

/**
 * One line of the in-flight figures: a stage, a product, or (with neither) the total. {@code value} counts the
 * agreed amount where underwriting has set one and the requested amount otherwise; {@code requested} is what
 * was asked for, so the difference is what underwriting has taken off.
 */
@JsonInclude(JsonInclude.Include.NON_NULL)
public class InFlightLineResponse {

    private String stage;
    private String product;
    private long count;
    private BigDecimal value;
    private BigDecimal requested;

    public String getStage() {
        return stage;
    }

    public void setStage(String stage) {
        this.stage = stage;
    }

    public String getProduct() {
        return product;
    }

    public void setProduct(String product) {
        this.product = product;
    }

    public long getCount() {
        return count;
    }

    public void setCount(long count) {
        this.count = count;
    }

    public BigDecimal getValue() {
        return value;
    }

    public void setValue(BigDecimal value) {
        this.value = value;
    }

    public BigDecimal getRequested() {
        return requested;
    }

    public void setRequested(BigDecimal requested) {
        this.requested = requested;
    }
}
