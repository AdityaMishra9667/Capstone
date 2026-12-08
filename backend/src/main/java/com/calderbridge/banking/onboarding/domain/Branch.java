package com.calderbridge.banking.onboarding.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.Instant;
import java.time.LocalDate;

/** A Calderbridge branch. Every customer is registered at exactly one. */
@Entity
@Table(name = "branch")
public class Branch {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "branch_ref", nullable = false, length = 16, unique = true)
    private String branchRef;

    @Column(nullable = false, length = 200)
    private String name;

    @Column(length = 80)
    private String town;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private Region region;

    @Column(name = "sort_code", length = 8)
    private String sortCode;

    @Column(name = "opened_on")
    private LocalDate openedOn;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    protected Branch() {
        // for JPA
    }

    public Branch(String branchRef, String name, String town, Region region, String sortCode, LocalDate openedOn) {
        this.branchRef = branchRef;
        this.name = name;
        this.town = town;
        this.region = region;
        this.sortCode = sortCode;
        this.openedOn = openedOn;
        this.createdAt = Instant.now();
    }

    public Long getId() {
        return id;
    }

    public String getBranchRef() {
        return branchRef;
    }

    public String getName() {
        return name;
    }

    public String getTown() {
        return town;
    }

    public Region getRegion() {
        return region;
    }

    public String getSortCode() {
        return sortCode;
    }

    public LocalDate getOpenedOn() {
        return openedOn;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }
}
