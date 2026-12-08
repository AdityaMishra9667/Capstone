package com.calderbridge.banking.lending.web.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;

/** A customer applying online. The application is made on their own customer record. */
public class MyApplicationCreateRequest {

    @NotBlank(message = "Choose the kind of loan")
    private String product;

    @NotNull(message = "Enter how much you would like to borrow")
    @DecimalMin(value = "0.01", message = "The amount must be at least £0.01")
    @Digits(integer = 10, fraction = 2, message = "Enter the amount in pounds and pence, like 12500.00")
    private BigDecimal requestedAmount;

    @NotNull(message = "Enter how many months you would like to repay over")
    private Integer termMonths;

    @NotBlank(message = "Tell us what the loan is for")
    @Size(max = 500, message = "Please keep this to 500 characters or fewer")
    private String purpose;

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
