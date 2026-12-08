package com.calderbridge.banking.lending.web.dto;

import jakarta.validation.constraints.Size;

/** A customer withdrawing their own application. The reason is optional for a customer. */
public class WithdrawRequest {

    @Size(max = 500, message = "Please keep this to 500 characters or fewer")
    private String reason;

    public String getReason() {
        return reason;
    }

    public void setReason(String reason) {
        this.reason = reason;
    }
}
