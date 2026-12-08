package com.calderbridge.banking.lending.web.dto;

import java.time.Instant;

/**
 * What anyone with the reference and the applicant's date of birth may know: the customer's status, and when it
 * last changed. Nothing else.
 */
public class StatusLookupResponse {

    private String applicationRef;
    private String product;
    private String status;
    private Instant lastUpdated;

    public String getApplicationRef() {
        return applicationRef;
    }

    public void setApplicationRef(String applicationRef) {
        this.applicationRef = applicationRef;
    }

    public String getProduct() {
        return product;
    }

    public void setProduct(String product) {
        this.product = product;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public Instant getLastUpdated() {
        return lastUpdated;
    }

    public void setLastUpdated(Instant lastUpdated) {
        this.lastUpdated = lastUpdated;
    }
}
