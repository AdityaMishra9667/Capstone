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
 * One stage an application has been in: who moved it, when, from what, and why. Written once and never changed (the
 * table refuses updates and deletes): the regulator asked to see exactly this. There are no setters.
 */
@Entity
@Table(name = "application_stage_change")
public class StageChange {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "application_id", nullable = false)
    private LoanApplication application;

    /** Null for the entry that records the application being submitted. */
    @Enumerated(EnumType.STRING)
    @Column(name = "from_stage", length = 20)
    private ApplicationStage fromStage;

    @Enumerated(EnumType.STRING)
    @Column(name = "to_stage", nullable = false, length = 20)
    private ApplicationStage toStage;

    @Column(length = 500)
    private String reason;

    @Column(name = "changed_by", nullable = false, length = 80)
    private String changedBy;

    @Column(name = "changed_at", nullable = false)
    private Instant changedAt;

    protected StageChange() {
        // for JPA
    }

    public StageChange(LoanApplication application, ApplicationStage fromStage, ApplicationStage toStage,
                       String reason, String changedBy, Instant changedAt) {
        this.application = application;
        this.fromStage = fromStage;
        this.toStage = toStage;
        this.reason = reason;
        this.changedBy = changedBy;
        this.changedAt = changedAt;
    }

    public Long getId() {
        return id;
    }

    public LoanApplication getApplication() {
        return application;
    }

    public ApplicationStage getFromStage() {
        return fromStage;
    }

    public ApplicationStage getToStage() {
        return toStage;
    }

    public String getReason() {
        return reason;
    }

    public String getChangedBy() {
        return changedBy;
    }

    public Instant getChangedAt() {
        return changedAt;
    }
}
