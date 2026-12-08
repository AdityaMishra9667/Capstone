package com.calderbridge.banking.lending.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

import java.time.Instant;

/**
 * One answer from the credit bureau. Every check is kept: each one leaves a search on the customer's credit file,
 * so how many there were matters. Only the Lending team see the score; a branch sees the band.
 */
@Entity
@Table(name = "credit_check")
public class CreditCheck {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "application_id", nullable = false)
    private LoanApplication application;

    @Column(nullable = false)
    private int score;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private CreditBand band;

    @Column(name = "bureau_reference", nullable = false, length = 40)
    private String bureauReference;

    @Column(name = "checked_by", nullable = false, length = 80)
    private String checkedBy;

    @Column(name = "checked_at", nullable = false)
    private Instant checkedAt;

    protected CreditCheck() {
        // for JPA
    }

    public CreditCheck(LoanApplication application, int score, String bureauReference, String checkedBy,
                       Instant checkedAt) {
        this.application = application;
        this.score = score;
        this.band = CreditBand.of(score);
        this.bureauReference = bureauReference;
        this.checkedBy = checkedBy;
        this.checkedAt = checkedAt;
    }

    public Long getId() {
        return id;
    }

    public LoanApplication getApplication() {
        return application;
    }

    public int getScore() {
        return score;
    }

    public CreditBand getBand() {
        return band;
    }

    public String getBureauReference() {
        return bureauReference;
    }

    public String getCheckedBy() {
        return checkedBy;
    }

    public Instant getCheckedAt() {
        return checkedAt;
    }
}
