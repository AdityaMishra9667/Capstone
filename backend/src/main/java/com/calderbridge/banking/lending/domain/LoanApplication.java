package com.calderbridge.banking.lending.domain;

import com.calderbridge.banking.onboarding.domain.Customer;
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
import jakarta.persistence.Version;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;

/**
 * A loan application by a {@link Customer}. A customer can have several, one open per product. The rules about which
 * stage moves are allowed live in {@code StagePolicy} and {@code ApplicationService}, not here.
 */
@Entity
@Table(name = "loan_application")
public class LoanApplication {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /** LA- and the id, five digits: LA-00042. Assigned once the row has an id. */
    @Column(name = "application_ref", nullable = false, length = 16, unique = true)
    private String applicationRef;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "customer_id", nullable = false)
    private Customer customer;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private Product product;

    /** What the customer asked for. */
    @Column(name = "requested_amount", nullable = false, precision = 12, scale = 2)
    private BigDecimal requestedAmount;

    @Column(name = "term_months", nullable = false)
    private int termMonths;

    @Column(nullable = false, length = 500)
    private String purpose;

    /** What underwriting agreed to lend. Never more than requested. Null until set. */
    @Column(name = "agreed_amount", precision = 12, scale = 2)
    private BigDecimal agreedAmount;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private ApplicationStage stage;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private Channel channel;

    /** The username of whoever submitted it: a branch user, the Lending team, or the customer. */
    @Column(name = "created_by", nullable = false, length = 80)
    private String createdBy;

    @Column(name = "submitted_at", nullable = false)
    private Instant submittedAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    /** The UK calendar day it was paid out. Set when, and only when, it is DISBURSED. */
    @Column(name = "disbursed_on")
    private LocalDate disbursedOn;

    /** Every change bumps it. An edit sends back the version it was made from (APPLICATION_CHANGED otherwise). */
    @Version
    @Column(nullable = false)
    private long version;

    protected LoanApplication() {
        // for JPA
    }

    public LoanApplication(String provisionalRef, Customer customer, Product product, BigDecimal requestedAmount,
                           int termMonths, String purpose, Channel channel, String createdBy, Instant submittedAt) {
        this.applicationRef = provisionalRef;
        this.customer = customer;
        this.product = product;
        this.requestedAmount = requestedAmount;
        this.termMonths = termMonths;
        this.purpose = purpose;
        this.stage = ApplicationStage.SUBMITTED;
        this.channel = channel;
        this.createdBy = createdBy;
        this.submittedAt = submittedAt;
        this.updatedAt = submittedAt;
    }

    /** What this application is worth in flight: the agreed amount once there is one, the requested amount until then. */
    public BigDecimal inFlightValue() {
        return agreedAmount != null ? agreedAmount : requestedAmount;
    }

    public Long getId() {
        return id;
    }

    public String getApplicationRef() {
        return applicationRef;
    }

    public void setApplicationRef(String applicationRef) {
        this.applicationRef = applicationRef;
    }

    public Customer getCustomer() {
        return customer;
    }

    public Product getProduct() {
        return product;
    }

    public BigDecimal getRequestedAmount() {
        return requestedAmount;
    }

    public void setRequestedAmount(BigDecimal requestedAmount) {
        this.requestedAmount = requestedAmount;
    }

    public int getTermMonths() {
        return termMonths;
    }

    public void setTermMonths(int termMonths) {
        this.termMonths = termMonths;
    }

    public String getPurpose() {
        return purpose;
    }

    public void setPurpose(String purpose) {
        this.purpose = purpose;
    }

    public BigDecimal getAgreedAmount() {
        return agreedAmount;
    }

    public void setAgreedAmount(BigDecimal agreedAmount) {
        this.agreedAmount = agreedAmount;
    }

    public ApplicationStage getStage() {
        return stage;
    }

    public void setStage(ApplicationStage stage) {
        this.stage = stage;
    }

    public Channel getChannel() {
        return channel;
    }

    public String getCreatedBy() {
        return createdBy;
    }

    public Instant getSubmittedAt() {
        return submittedAt;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }

    public void setUpdatedAt(Instant updatedAt) {
        this.updatedAt = updatedAt;
    }

    public LocalDate getDisbursedOn() {
        return disbursedOn;
    }

    public void setDisbursedOn(LocalDate disbursedOn) {
        this.disbursedOn = disbursedOn;
    }

    public long getVersion() {
        return version;
    }
}
