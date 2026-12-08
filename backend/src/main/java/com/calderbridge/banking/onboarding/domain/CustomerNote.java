package com.calderbridge.banking.onboarding.domain;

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

/** Something that happened with a {@link Customer} — a branch visit, a call, an email, a check. Written once; never edited. */
@Entity
@Table(name = "customer_note")
public class CustomerNote {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "customer_id", nullable = false)
    private Customer customer;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private NoteType type;

    @Column(nullable = false, length = 200)
    private String subject;

    @Column(length = 2000)
    private String detail;

    @Column(name = "occurred_at", nullable = false)
    private Instant occurredAt;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    /**
     * The username of whoever logged it. Null for the notes the contractor's system carried over, which never
     * recorded who wrote them.
     */
    @Column(name = "created_by", length = 80)
    private String createdBy;

    protected CustomerNote() {
        // for JPA
    }

    public CustomerNote(Customer customer, NoteType type, String subject, String detail, Instant occurredAt,
                        String createdBy, Instant createdAt) {
        this.customer = customer;
        this.type = type;
        this.subject = subject;
        this.detail = detail;
        this.occurredAt = occurredAt;
        this.createdBy = createdBy;
        this.createdAt = createdAt;
    }

    public Long getId() {
        return id;
    }

    public Customer getCustomer() {
        return customer;
    }

    public NoteType getType() {
        return type;
    }

    public String getSubject() {
        return subject;
    }

    public String getDetail() {
        return detail;
    }

    public Instant getOccurredAt() {
        return occurredAt;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public String getCreatedBy() {
        return createdBy;
    }
}
