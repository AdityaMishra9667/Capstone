package com.calderbridge.banking.lending.web.dto;

import java.time.Instant;
import java.util.List;

/**
 * How much is in flight: every application at SUBMITTED, SCREENING, UNDERWRITING or APPROVED, by stage and by
 * product, summed by the database. Every stage and every product is listed, zero included.
 */
public class InFlightResponse {

    private Instant asAt;
    private List<InFlightLineResponse> byStage;
    private List<InFlightLineResponse> byProduct;
    private InFlightLineResponse total;

    public Instant getAsAt() {
        return asAt;
    }

    public void setAsAt(Instant asAt) {
        this.asAt = asAt;
    }

    public List<InFlightLineResponse> getByStage() {
        return byStage;
    }

    public void setByStage(List<InFlightLineResponse> byStage) {
        this.byStage = byStage;
    }

    public List<InFlightLineResponse> getByProduct() {
        return byProduct;
    }

    public void setByProduct(List<InFlightLineResponse> byProduct) {
        this.byProduct = byProduct;
    }

    public InFlightLineResponse getTotal() {
        return total;
    }

    public void setTotal(InFlightLineResponse total) {
        this.total = total;
    }
}
