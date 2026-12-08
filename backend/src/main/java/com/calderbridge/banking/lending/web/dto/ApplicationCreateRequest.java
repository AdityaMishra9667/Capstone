package com.calderbridge.banking.lending.web.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;

/**
 * Staff taking an application for a customer. Money is a string with at most two decimal places
 * ({@code "12500.00"}). The product's own limits on the amount and the term are checked by the server.
 */
public class ApplicationCreateRequest {

    @NotBlank(message = "Choose the customer")
    private String customerRef;

    @NotBlank(message = "Choose the product")
    private String product;

    @NotNull(message = "Enter the amount requested")
    @DecimalMin(value = "0.01", message = "The amount must be at least £0.01")
    @Digits(integer = 10, fraction = 2, message = "Enter the amount in pounds and pence, like 12500.00")
    private BigDecimal requestedAmount;

    @NotNull(message = "Enter the term in months")
    private Integer termMonths;

    @NotBlank(message = "Say what the loan is for")
    @Size(max = 500, message = "The purpose must be 500 characters or fewer")
    private String purpose;

    public String getCustomerRef() {
        return customerRef;
    }

    public void setCustomerRef(String customerRef) {
        this.customerRef = customerRef == null ? null : customerRef.trim().toUpperCase();
    }

    public String getProduct() {
        return product;
    }

    public void setProduct(String product) {
        this.product = product;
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
}
