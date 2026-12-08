package com.calderbridge.banking.lending.web.dto;

import java.time.Instant;

/**
 * One credit check, for the Lending team. Newest first in a list.
 */
public class CreditCheckResponse {

    private int score;
    private String band;
    private String bureauReference;
    private Instant checkedAt;
    private String checkedBy;

    public int getScore() {
        return score;
    }

    public void setScore(int score) {
        this.score = score;
    }

    public String getBand() {
        return band;
    }

    public void setBand(String band) {
        this.band = band;
    }

    public String getBureauReference() {
        return bureauReference;
    }

    public void setBureauReference(String bureauReference) {
        this.bureauReference = bureauReference;
    }

    public Instant getCheckedAt() {
        return checkedAt;
    }

    public void setCheckedAt(Instant checkedAt) {
        this.checkedAt = checkedAt;
    }

    public String getCheckedBy() {
        return checkedBy;
    }

    public void setCheckedBy(String checkedBy) {
        this.checkedBy = checkedBy;
    }
}
