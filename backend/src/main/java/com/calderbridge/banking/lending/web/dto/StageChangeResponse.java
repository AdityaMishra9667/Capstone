package com.calderbridge.banking.lending.web.dto;

import java.time.Instant;

/**
 * One stage an application has been in, for the Lending team. {@code fromStage} is null for the entry that
 * records the application being submitted. {@code changedBy} is a person's name.
 */
public class StageChangeResponse {

    private String fromStage;
    private String toStage;
    private String reason;
    private Instant changedAt;
    private String changedBy;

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

    public Instant getChangedAt() {
        return changedAt;
    }

    public void setChangedAt(Instant changedAt) {
        this.changedAt = changedAt;
    }

    public String getChangedBy() {
        return changedBy;
    }

    public void setChangedBy(String changedBy) {
        this.changedBy = changedBy;
    }
}
