package com.calderbridge.banking.lending.web.dto;

import java.time.Instant;

/**
 * One step of an application's journey, as the customer sees it. Oldest first.
 */
public class JourneyStepResponse {

    private String status;
    private Instant at;

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public Instant getAt() {
        return at;
    }

    public void setAt(Instant at) {
        this.at = at;
    }
}
