package com.calderbridge.banking.lending.web.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;

/**
 * Move an application to another stage. {@code fromStage} is the stage you saw; if it has moved since, the move is
 * refused with STALE_STAGE. Declining, withdrawing and going back need a {@code reason}. Approving needs an
 * {@code agreedAmount}, here or set earlier during underwriting.
 */
public class StageChangeRequest {

    @NotBlank(message = "Send the stage you saw")
    private String fromStage;

    @NotBlank(message = "Choose the stage to move to")
    private String toStage;

    @Size(max = 500, message = "The reason must be 500 characters or fewer")
    private String reason;

    @DecimalMin(value = "0.01", message = "The agreed amount must be at least £0.01")
    @Digits(integer = 10, fraction = 2, message = "Enter the agreed amount in pounds and pence, like 12500.00")
    private BigDecimal agreedAmount;

    public String getFromStage() {
        return fromStage;
    }

    public void setFromStage(String fromStage) {
        this.fromStage = fromStage;
    }

    public String getToStage() {
        return toStage;
    }

    public void setToStage(String toStage) {
        this.toStage = toStage;
    }

    public String getReason() {
        return reason;
    }

    public void setReason(String reason) {
        this.reason = reason;
    }

    public BigDecimal getAgreedAmount() {
        return agreedAmount;
    }

    public void setAgreedAmount(BigDecimal agreedAmount) {
        this.agreedAmount = agreedAmount;
    }
}
