package com.calderbridge.banking.lending.web.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;

/**
 * The Lending team correcting an application. Send every field, and the version the application had when you
 * opened it. {@code agreedAmount} may be sent only during underwriting; leaving it out there clears it.
 */
public class ApplicationUpdateRequest {

    @NotNull(message = "Send the version of the application you opened")
    private Long version;

    @NotNull(message = "Enter the amount requested")
    @DecimalMin(value = "0.01", message = "The amount must be at least £0.01")
    @Digits(integer = 10, fraction = 2, message = "Enter the amount in pounds and pence, like 12500.00")
    private BigDecimal requestedAmount;

    @NotNull(message = "Enter the term in months")
    private Integer termMonths;

    @NotBlank(message = "Say what the loan is for")
    @Size(max = 500, message = "The purpose must be 500 characters or fewer")
    private String purpose;

    @DecimalMin(value = "0.01", message = "The agreed amount must be at least £0.01")
    @Digits(integer = 10, fraction = 2, message = "Enter the agreed amount in pounds and pence, like 12500.00")
    private BigDecimal agreedAmount;

    public Long getVersion() {
        return version;
    }

    public void setVersion(Long version) {
        this.version = version;
    }

    public BigDecimal getRequestedAmount() {
        return requestedAmount;
    }

    public void setRequestedAmount(BigDecimal requestedAmount) {
        this.requestedAmount = requestedAmount;
    }

    public Integer getTermMonths() {
        return termMonths;
    }

    public void setTermMonths(Integer termMonths) {
        this.termMonths = termMonths;
    }

    public String getPurpose() {
        return purpose;
    }

    public void setPurpose(String purpose) {
        this.purpose = purpose;
    }

    public BigDecimal getAgreedAmount() {
        return agreedAmount;
    }

    public void setAgreedAmount(BigDecimal agreedAmount) {
        this.agreedAmount = agreedAmount;
    }
}
